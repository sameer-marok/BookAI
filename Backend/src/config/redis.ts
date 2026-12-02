import IORedis from "ioredis";
import { env } from "../config/env.js";
// Redis connection configuration
export const redisConnection = new IORedis({
    host:  env.redis.host, // Redis server host
    port:  env.redis.port, // Redis server port
    maxRetriesPerRequest: null, // Disable automatic retries for failed requests
});