import express from "express";
import { User } from "../models/User";
import { authenticate } from "../middleware/auth";

const router = express.Router();

router.post("/register-device", authenticate, async (req, res) => {
    try {
        const { fcmToken } = req.body;

        if (!fcmToken) {
            return res.status(400).json({
                message: "FCM token is required",
            });
        }

        const user = await User.findOneAndUpdate(
            // find the user by their Firebase UID
            { firebaseUid: req.user?.firebaseUid },
            // add the FCM token if it doesn't already exist in the user's list of tokens
            { $addToSet: { fcmTokens: fcmToken } },
            // return the updated user document
            { new: true }
        );

        if (!user) {
            return res.status(404).json({
                message: "User not found",
            });
        }

        return res.status(200).json({
            message: "Device registered successfully",
        });

    } catch (error) {
        console.error("Failed to register device:", error);

        return res.status(500).json({
            message: "Failed to register device",
        });
    }
});

export default router;