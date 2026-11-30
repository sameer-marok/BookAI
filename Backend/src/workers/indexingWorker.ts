import { Worker } from "bullmq";
import { redisConnection } from "../config/redis.js";
import { Book } from "../models/Book.js";
import { indexBook } from "../services/indexingService.js";
import { connectToDatabase } from "../config/mongodb.js";

type IndexingJobData = {
    bookId: string;
    userId: string;
};

async function startWorker() {
    // Connect to the MongoDB database
    await connectToDatabase()

    // Worker to process book indexing jobs from the "book-indexing" queue
    const indexingWorker = new Worker<IndexingJobData>(
        "book-indexing",
        async (job) => {
            const { bookId, userId } = job.data;

            console.log(`Starting indexing for book: ${bookId}`);

            // Update the indexing status to "processing" in the database
            await Book.findByIdAndUpdate(
                bookId, 
                { indexingStatus: "processing" }
            );

            // We'll call the actual indexing service here
            try {
                const totalChunks = await indexBook(bookId, userId);

                await Book.findByIdAndUpdate(bookId, {
                    indexingStatus: "completed"
                })
                
                console.log(`Indexing completed for book: ${bookId}, total chunks: ${totalChunks}`);
            } catch (error) {
                await Book.findByIdAndUpdate(bookId, {
                    indexingStatus: "failed",
                });

                throw error;
            }
        },
        {
            connection: redisConnection,
        }
    );

    indexingWorker.on("completed", (job) => {
        console.log(`Indexing job completed: ${job.id}`);
    });

    indexingWorker.on("failed", (job, error) => {
        console.error(`Indexing job failed: ${job?.id}`, error);
    });

    console.log("Indexing worker started");
}

startWorker();