KevnChat 🔐

KevnChat is a sophisticated, real-time messaging application for Android that prioritizes user privacy through custom-built encryption and secure authentication.

🌟 Key Features

🛡️ Privacy & Encryption

Personalized Letter Shift Cipher: Every user has a custom "Shift Value" saved to their profile. Messages are encrypted in real-time, appearing as gibberish in the database and only decoded on the recipient's device.

Local Passcode Security: A mandatory 4-digit PIN is required to open the app or perform sensitive actions, ensuring that your physical device remains secure.

⚡ Real-Time Communication

Instant Messaging: Powered by Firebase Realtime Database for sub-second message delivery.

Smart Notifications: Integrates Firebase Cloud Messaging (FCM) and Pipedream workflows to wake up devices and notify users of new messages even when the app is closed.

🎨 Extraordinary UI/UX

Modern Design: Features a premium interface with smooth gradients, rounded card layouts, and intuitive navigation.

Dynamic Avatars: Customizable user profiles with gender-based avatars that sync across devices.

Content Management: Users can long-press to delete individual messages or entire conversations, removing data permanently from the cloud.

🛠️ Tech Stack

Language: Java

Backend: Google Firebase (Auth, Realtime Database, Cloud Messaging)

Integration: Pipedream (Automation Workflows)

Architecture: MVVM Design Pattern

Libraries: Glide (Image Loading), CircleImageView, Material Components

🔒 Privacy Statement

KevnChat is built with a "Privacy First" mindset. No plain-text messages are stored in a readable format on the server. The encryption keys (Shift Values) are tied to individual user authentication tokens, meaning not even the database administrator can read your conversations without your unique account access.

📈 Current Status

This project is currently in the late-stage development phase. To protect proprietary encryption logic, the source code is kept in a Private Repository. For inquiries regarding code reviews or professional collaboration, please contact the repository owner.

Created by Kevn - Focused on Secure Connectivity.
