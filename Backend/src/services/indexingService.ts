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

     // 3. Generate embeddings and save in batches
    const BATCH_SIZE = 100;

    for (let i = 0; i < chunks.length; i += BATCH_SIZE) {
        const batch = chunks.slice(i, i + BATCH_SIZE);

        const embeddings = await generateEmbeddings(batch);

        const documents = batch.map((chunk, index) => ({
            bookId: book._id,
            userId: book.userId,
            chunkIndex: i + index,
            text: chunk,
            embedding: embeddings[index],
        }));

        // 4. Save chunks and embeddings to MongoDB
        await BookChunk.insertMany(documents);
    }

    return chunks.length
}
