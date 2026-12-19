import {Router} from 'express';
import { authenticate } from "../middleware/auth.js"
import { User } from '../models/User.js';
import { Book } from '../models/Book.js';
import multer from "multer";
import { randomUUID } from "node:crypto";
import { DeleteObjectCommand } from "@aws-sdk/client-s3";
import { uploadPdf } from "../services/s3Service.js";
import { s3 } from "../config/s3.js";
import { env } from "../config/env.js";
import mongoose from "mongoose";
import { createUploadUrl } from "../services/s3UploadService.js";
import { HeadObjectCommand } from "@aws-sdk/client-s3";
import { extractPdfText } from "../services/pdfService.js";
import { chunkText } from "../services/chunkService.js";
import { generateEmbeddings } from "../services/embeddingService.js";
import { BookChunk } from '../models/BookChunk.js';
import { answerBookQuestion } from "../services/ragService.js";
import { addIndexingJob } from "../queues/indexingQueue.js";

const router = Router();

// Configure multer for handling file uploads in memory
const upload = multer({
    storage: multer.memoryStorage(), // Store uploaded files in memory as Buffer objects
    limits: {
        fileSize: 20 * 1024 * 1024, // 20 MB
        files: 1,
    },
});

// Route to fetch all books associated with the authenticated user
router.get("/", authenticate, async (req, res) => {
    try {
        // Find the user associated with the authenticated request
        const user = await User.findOne({
            firebaseUid: req.user?.firebaseUid
        })

        if (!user) {
            return res.status(404).json({
                message: "User not found"
            })
        }

        // Fetch all books associated with the user
        const books = await Book.find({
            userId: user._id // Filter books by the user's ID (MongoDB ObjectId)
        })

        // Respond with the list of books, mapping each book to include only the id and title
        res.json(books.map(book => ({
            id: book._id.toString(),
            title: book.title,
            indexingStatus: book.indexingStatus ?? "pending", // Default to "pending" if indexing status is not set
        })))

    } catch (error) {
        console.error("Failed to fetch books", error);

        res.status(500).json({
            message: "Failed to fetch books",
        });
    }
})

// Route to generate a pre-signed upload URL for a new book PDF
router.post("/upload-url", authenticate, async (req, res) => {
    try {
        const {title} = req.body

        if (typeof title !== "string" || !title.trim()) {
            return res.status(400).json({
                message: "Title is required",
            });
        }

        const user = await User.findOne({
            firebaseUid: req.user?.firebaseUid,
        });

        if (!user) {
            return res.status(404).json({
                message: "User not found",
            });
        }

         // Generate a unique MongoDB ID before uploading
         // this would be the document id (_id) we will later use to create book in mongoDB
        const bookId = new mongoose.Types.ObjectId();

        // Generate the S3 object key
        const fileKey = `users/${user._id}/books/${bookId}.pdf`;

        // Generate a temporary URL for uploading
        const uploadUrl = await createUploadUrl({ fileKey });

        return res.status(200).json({
            bookId: bookId.toString(),
            fileKey,
            uploadUrl,
        });

    } catch (error) {
        console.error("Failed to generate upload URL", error);

        return res.status(500).json({
            message: "Failed to generate upload URL",
        });
    }
})

// Route to confirm that a book PDF has been successfully uploaded to S3
// and create the corresponding MongoDB document
router.post("/confirm-upload", authenticate, async (req, res) => {
    try {
        const { bookId, title, fileKey } = req.body;

        if (
            typeof bookId !== "string" ||
            !mongoose.isValidObjectId(bookId) ||
            typeof title !== "string" ||
            !title.trim() ||
            typeof fileKey !== "string"
        ) {
            return res.status(400).json({
                message: "Invalid upload details",
            });
        }
        
        const user = await User.findOne({
            firebaseUid: req.user?.firebaseUid,
        });

        if (!user) {
            return res.status(404).json({
                message: "User not found",
            });
        }

        // Check if the book already exists for this user
        const existingBook = await Book.findOne({
            _id: bookId,
            userId: user._id,
        });

        // If the book already exists, return its details instead of creating a new one
        if (existingBook) {
            return res.status(200).json({
                id: existingBook._id.toString(),
                title: existingBook.title,}
            );
        }

        // Ensure the key belongs to the authenticated user and book
        const expectedFileKey =
            `users/${user._id}/books/${bookId}.pdf`;

        if (fileKey !== expectedFileKey) {
            return res.status(400).json({
                message: "Invalid file key",
            });
        }

        // Verify that the PDF exists in S3
        const s3Object = await s3.send(
            new HeadObjectCommand({
                Bucket: env.aws.s3Bucket,
                Key: fileKey,
            })
        );
    
        if (s3Object.ContentType !== "application/pdf") {
            return res.status(400).json({
                message: "Uploaded file is not a PDF",
            });
        }

        // Create MongoDB document only after verifying S3
        let book;

        try {
            book = await Book.create({
                _id: new mongoose.Types.ObjectId(bookId),
                userId: user._id,
                title: title.trim(),
                fileKey,
            });

            // Add indexing job to the queue after creating book
            await addIndexingJob({
                bookId: book._id.toString(),
                userId: user._id.toString(),
            });
            
        } catch (error) {
            console.error("Failed to create book in MongoDB", error);

            // MongoDB creation failed, delete the uploaded PDF from S3
            try {
                await s3.send(
                    new DeleteObjectCommand({
                        Bucket: env.aws.s3Bucket,
                        Key: fileKey,
                    })
                );
            } catch (cleanupError) {
                console.error("Failed to delete PDF from S3", cleanupError);
            }

            throw error;
        }

        return res.status(201).json({
            id: book._id.toString(),
            title: book.title,
        });

    } catch (error) {
        console.error("Failed to confirm upload", error);
        return res.status(500).json({
            message: "Failed to confirm book upload",
        });
    }
})

// Route to ask a question about a specific book using the RAG service
router.post("/:bookId/ask", authenticate, async (req, res) => {
    try {
        const { bookId } = req.params;
        const { question, history } = req.body;

        if (typeof bookId !== "string") {
            return res.status(400).json({
                message: "Invalid book ID",
            });
        }

        if (!question || typeof question !== "string" || !question.trim()) {
            return res.status(400).json({
                message: "Question is required",
            });
        }

        if (
             history !== undefined &&
             (!Array.isArray(history) ||
                 history.some(
                     (message) =>
                         !message ||
                         (message.role !== "user" && message.role !== "assistant") ||
                         typeof message.content !== "string"
                 ))
         ) {
             return res.status(400).json({
                 message: "Invalid conversation history",
             });
         }

         if (history && history.length > 10) {
             return res.status(400).json({
                 message: "Conversation history must contain at most 10 messages",
             });
         }

        const user = await User.findOne({
            firebaseUid: req.user?.firebaseUid,
        });

        if (!user) {
            return res.status(404).json({
                message: "User not found",
            });
        }

        const book = await Book.findOne({
            _id: bookId,
            userId: user._id,
        });

        if (!book) {
            return res.status(404).json({
                message: "Book not found",
            });
        }

        // Ensure the book has finished indexing before answering questions
        if (book.indexingStatus !== "completed") {
            return res.status(409).json({
                message:
                    book.indexingStatus === "failed"
                        ? "Book indexing failed. Please try indexing again."
                        : "Book is still being indexed. Please try again later.",
                indexingStatus: book.indexingStatus,
            });
        }

        const answer = await answerBookQuestion(question, bookId, history);

        return res.json({ answer });

    } catch (error) {
        console.error("Error answering book question:", error);

        return res.status(500).json({
            message: "Failed to answer question",
        });
    }
});


// Get indexing status for a specific book
router.get("/:bookId/status", authenticate, async (req, res) => {
    try {
        const { bookId } = req.params;

        // Validate book ID
        if (
            typeof bookId !== "string" ||
            !mongoose.isValidObjectId(bookId)
        ) {
            return res.status(400).json({
                message: "Invalid book ID",
            });
        }

        // Find the authenticated user
        const user = await User.findOne({
            firebaseUid: req.user?.firebaseUid,
        });

        if (!user) {
            return res.status(404).json({
                message: "User not found",
            });
        }

        // Find the book and verify ownership
        const book = await Book.findOne({
            _id: bookId,
            userId: user._id,
        });

        if (!book) {
            return res.status(404).json({
                message: "Book not found",
            });
        }

        return res.json({
            bookId: book._id.toString(),
            indexingStatus: book.indexingStatus,
        });

    } catch (error) {
        console.error("Error retrieving indexing status:", error);

        return res.status(500).json({
            message: "Failed to retrieve indexing status",
        });
    }
});

// Request indexing for a book whose previous indexing attempt failed
router.post("/:bookId/request-indexing", authenticate, async (req, res) => {
    try {
        const { bookId } = req.params;

        // Validate book ID
        if (!mongoose.isValidObjectId(bookId)) {
            return res.status(400).json({
                message: "Invalid book ID",
            });
        }

        // Find the authenticated user
        const user = await User.findOne({
            firebaseUid: req.user?.firebaseUid,
        });

        if (!user) {
            return res.status(404).json({
                message: "User not found",
            });
        }

        // Verify that the book belongs to this user
        const book = await Book.findOne({
            _id: bookId,
            userId: user._id,
        });

        if (!book) {
            return res.status(404).json({
                message: "Book not found",
            });
        }

        // Only allow indexing requests for books that failed indexing
        if (book.indexingStatus !== "failed") {
            return res.status(409).json({
                message: "Book cannot be indexed in its current state",
                indexingStatus: book.indexingStatus,
            });
        }

        // Reset status before requesting a new indexing job
        book.indexingStatus = "pending";
        await book.save();

        try {
            await addIndexingJob({
                bookId: book._id.toString(),
                userId: user._id.toString(),
            });
        } catch (error) {
            // If enqueueing fails, revert the status to failed
            await Book.updateOne(
                {
                    _id: book._id,
                    indexingStatus: "pending",
                },
                {
                    $set: { indexingStatus: "failed" },
                }
            );

            throw error;
        }

        return res.json({
            bookId: book._id.toString(),
            indexingStatus: book.indexingStatus,
        });

    } catch (error) {
        console.error("Failed to request book indexing:", error);

        return res.status(500).json({
            message: "Failed to request book indexing",
        });
    }
});

// DEPRECATED: The route to extract text from a PDF of a specific book
// New method: Extract is handled via the RAG service for question answering
// Route to extract text from a PDF of a specific book
router.get("/:bookId/extract", authenticate, async (req, res) => {
    try {
        const {bookId} = req.params

        if (!mongoose.isValidObjectId(bookId)) {
            return res.status(400).json({
                message: "Invalid book ID",
            });
        }

        const user = await User.findOne({
            firebaseUid: req.user?.firebaseUid,
        });

        if (!user) {
            return res.status(404).json({
                message: "User not found",
            });
        }

        const book = await Book.findOne({
            _id: bookId,
            userId: user._id,
        });

        if (!book) {
            return res.status(404).json({
                message: "Book not found",
            });
        }

        const text = await extractPdfText(book.fileKey);

        // Split the extracted text into chunks
        const chunks = chunkText(text);

        const embeddings = await generateEmbeddings(chunks)

        const chunkDocuments = chunks.map((chunk, index) => ({
            bookId: book._id,
            userId: user._id,
            chunkIndex: index,
            text: chunk,
            embedding: embeddings[index],
        }));

        await BookChunk.insertMany(chunkDocuments);

        return res.json({
            bookId: book.id,
            title: book.title,
            totalChunks: chunks.length,
            totalEmbeddings: embeddings.length,
            embeddingDimensions: embeddings[0]?.length ?? 0,
        });

    } catch (error) {
        console.error("Failed to extract PDF text", error);

        return res.status(500).json({
            message: "Failed to extract PDF text",
        });
    }
})

// DEPRECATED: This route is used to upload a PDF for a specific book via backend
// New method: Upload directly from Android to S3 using pre-signed URLs
// Route to upload a PDF for a specific book
router.post("/upload", authenticate, upload.single("file"), async (req, res) => {
    let fileKey: string | undefined;
    let uploadedToS3 = false;

    try {
        const { title } = req.body;
        const file = req.file; // file type is coming from multer

        if (typeof title !== "string" || !title.trim()) {
            return res.status(400).json({
                message: "Title is required",
            });
        }

        if (!file) {
            return res.status(400).json({
                message: "PDF file is required",
            });
        }

        // Basic PDF validation
        if (
            file.mimetype !== "application/pdf" ||
            file.buffer.subarray(0, 5).toString() !== "%PDF-" // Check the PDF file header for validity
        ) {
            return res.status(400).json({
                message: "A valid PDF file is required",
            });
        }

        const user = await User.findOne({
            firebaseUid: req.user?.firebaseUid,
        });

        if (!user) {
            return res.status(404).json({
                message: "User not found",
            });
        }

        // Generate a unique key for this user's PDF
        fileKey = `users/${user._id}/books/${randomUUID()}.pdf`;

        await uploadPdf({
            fileKey,
            buffer: file.buffer,
            contentType: "application/pdf",
        });

        uploadedToS3 = true;

        // Save metadata only after S3 upload succeeds
        const book = await Book.create({
            userId: user._id,
            title: title.trim(),
            fileKey,
        });

        return res.status(201).json({
            id: book._id.toString(),
            title: book.title,
        });
    } catch (error) {
        console.error("Failed to upload book", error);

        // Avoid leaving an orphaned PDF if MongoDB creation fails
        if (uploadedToS3 && fileKey) {
            try {
                await s3.send(
                    new DeleteObjectCommand({
                        Bucket: env.aws.s3Bucket,
                        Key: fileKey,
                    }),
                );
            } catch (cleanupError) {
                console.error("Failed to clean up S3 object", cleanupError);
            }
        }

        return res.status(500).json({
            message: "Failed to upload book",
        });
    }
});


export default router