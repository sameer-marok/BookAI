import OpenAI from "openai";
import { env } from "../config/env.js";
import { generateEmbeddings } from "./embeddingService.js";
import { searchBookChunks } from "./vectorSearchService.js";

const openai = new OpenAI({
    apiKey: env.openai.apiKey,
});

// Type representing a message in the chat history with role and content
type ChatHistoryMessage = {
    role: "user" | "assistant";
    content: string;
};

// Service for answering questions about books using retrieved relevant chunks and OpenAI's GPT model
export async function answerBookQuestion(
    question: string,
    bookId: string,
    history: ChatHistoryMessage[] = []
): Promise<string> {

    // Build a contextual query using recent conversation history
    const maxHistoryLength = 6000;

    const retrievalQuery = [
    ...history.map(message => `${message.role}: ${message.content}`),
        `user: ${question}`,
    ].join("\n")
    .slice(-maxHistoryLength) // Keep only the last maxHistoryLength characters of the query

    // 1. Generate embedding for the contextual query
    const [queryEmbedding] = await generateEmbeddings([retrievalQuery]);

    // 2. Retrieve relevant chunks from the selected book
    const relevantChunks = await searchBookChunks(bookId, queryEmbedding);

    if (relevantChunks.length === 0) {
        return "I couldn't find relevant information in this book to answer your question.";
    }

    console.log("Retrieved chunks:", relevantChunks);

    // 3. Combine retrieved chunks into context
    const context = relevantChunks
        .map(chunk => chunk.text)
        .join("\n\n");

    // 3.1 Format conversation history
    const conversationHistory = history
        .map(message => `${message.role}: ${message.content}`)
        .join("\n\n");

    // 4. Generate an answer using the retrieved context
    const response = await openai.responses.create({
        model: "gpt-6.1-terra",
        instructions: `
            You are an assistant that answers questions about books.

            Answer the user's latest question using only the provided book context.
            Use conversation history to understand references and follow-up questions.
            
            If the context does not contain enough information to answer,
            politely explain that you couldn't find the answer in the book.

            Do not:
            - Ask the user to provide or share more text.
            - Mention "provided context", "provided excerpts", or retrieved chunks.
            - Invent information or make assumptions to fill gaps.

            Keep answers natural, concise, and conversational.
        `,
        input: `
            Book context:
            ${context}

            Conversation history:
            ${conversationHistory || "No previous conversation."}

            User question:
            ${question}
        `,
    });

    return response.output_text;
}