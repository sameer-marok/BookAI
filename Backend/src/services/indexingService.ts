
import mongoose from "mongoose";
import { Book } from "../models/Book.js";
import { BookChunk } from "../models/BookChunk.js";
import { extractPdfText } from "./pdfService.js";
import { chunkText } from "./chunkService.js";
import { generateEmbeddings } from "./embeddingService.js";

export async function indexBook(bookId: string, userId: string) {
    const book = await Book.findOne({
        _id: bookId,
        userId
    })

    if (!book) {
        throw new Error("Book not found");
    }

    // 1. Extract text from PDF
    const text = await extractPdfText(book.fileKey)

    // 2. Split text into chunks
    const chunks = chunkText(text)

    if (chunks.length === 0) {
        throw new Error("No text found in PDF");
    }

    // Remove existing chunks to support retries/re-indexing
    await BookChunk.deleteMany({
        bookId: book._id
    })

    try {
        // 3. Generate embeddings and save chunks in batches
        const BATCH_SIZE = 100;

        for (let i = 0; i < chunks.length; i += BATCH_SIZE) {
            // Get the next batch of chunks
            const batch = chunks.slice(i, i + BATCH_SIZE);

            // Generate an embedding for each chunk in this batch
            const embeddings = await generateEmbeddings(batch);

            // Combine each chunk with its corresponding embedding and metadata
            const documents = batch.map((chunk, index) => ({
                bookId: book._id,
                userId: book.userId,
                chunkIndex: i + index,
                text: chunk,
                embedding: embeddings[index],
            }));

            // 4. Insert this batch into MongoDB
            await BookChunk.insertMany(documents);
        }
    } catch (error) {
        // If any batch fails, remove all chunks already inserted for this book.
        // This prevents incomplete indexing from being used for answering questions.
        await BookChunk.deleteMany({
            bookId: book._id,
        });

        // Rethrow the error so BullMQ can retry the indexing job
        throw error;
    }

    // Return the total number of successfully indexed chunks
    return chunks.length;
}
