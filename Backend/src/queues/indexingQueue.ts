import { Queue } from "bullmq";
import { redisConnection } from "../config/redis.js";

// Data structure for indexing job payloads
type IndexingJobData = {
    bookId: string;
    userId: string;
};

// Queue for handling book indexing tasks
export const indexingQueue = new Queue<IndexingJobData>("book-indexing", {
    connection: redisConnection,
});

// Function to add a new indexing job to the queue
export async function addIndexingJob(data: IndexingJobData) {
    await indexingQueue.add(
        "index-book", // Job name for indexing a book
        data, // Job payload containing bookId and userId
        { // Job options such as jobId, attempts, and backoff strategy
            jobId: data.bookId, // Use bookId as the unique job identifier
            attempts: 3,
            backoff: {
                type: "exponential",
                delay: 5000,
            },
            removeOnComplete: true, // Automatically remove job from the queue when completed
            removeOnFail: true, // Automatically remove job from the queue when it fails
        }
    );
}