import IORedis from "ioredis";

// Redis connection configuration
export const redisConnection = new IORedis({
    host: "127.0.0.1", // Redis server host
    port: 6379, // Redis server port
    maxRetriesPerRequest: null, // Disable automatic retries for failed requests
});