import express from "express";
import healthRouter from "./routes/health.js"
import authRouter from "./routes/auth.js"
import bookRouter from "./routes/books.js"
import notificationRoutes from "./routes/notifications.js"
import "./config/firebase.js"; // Initialize Firebase configuration
import { errorHandler } from "./middleware/errorHandler.js";

const app = express();

// Middleware to parse JSON request bodies
app.use(express.json());

app.use("/api", healthRouter);
app.use("/api/auth", authRouter);
app.use("/api/books", bookRouter)
app.use("/api/notifications", notificationRoutes);

// Error handling middleware must be registered after all routes
app.use(errorHandler);

export default app;