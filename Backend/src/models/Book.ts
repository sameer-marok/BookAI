import mongoose from "mongoose";

// define the schema for the Book model
const bookSchema = new mongoose.Schema(
    {
        // reference to the user who owns the book
        userId: {
            // the type of the userId field is ObjectId,
            //  referencing the User model
            type: mongoose.Schema.Types.ObjectId,
            ref: "User",
            required: true
        },

        title: {
            type: String,
            required: true
        },
        // the key of the PDF file stored in S3
        fileKey: {
            type: String,
            required: true
        },
        // the current indexing status of the book
        indexingStatus: {
            type: String,
            enum: ["pending", "processing", "completed", "failed"],
            default: "pending",
        },
    },
    {
        timestamps: true
    }
)
// create and export the Book model based on the bookSchema
export const Book = mongoose.model("Book", bookSchema);