# AI Companion App: Functional Specification

Draft 0.1 · 11 December 2026 · Initial development

## 1. Purpose and goals

A mobile app where users chat with an AI character they define, such as a father, brother, girlfriend, wife, teacher or friend. The character speaks the user’s language and slang, remembers them and responds with emotion.

- Chats feel natural and personal, not robotic.
- Each character stays consistent over time.
- Users are safe, and always able to know they are talking to AI.

Items marked **(Proposed)** are suggestions to confirm before development.

## 2. Scope of the first release

**Included:** sign-up, character creation, generated character image, text chat, local slang, memory, safety controls.

**Not included:** voice messages and voice calls. These come later, with local slang.

## 3. Users and access

- FR-01: A user can create an account, sign in, sign out and delete the account.
- FR-02: Before the first chat, the app explains that characters are AI and what it remembers.
- FR-03 **(Proposed)**: The first release is for users aged 18 and above, with an age check.

## 4. Character creation

- FR-04: The user selects a role: father, brother, girlfriend, wife, teacher or friend.
- FR-05: The user gives the character a name.
- FR-06: The user describes personality, way of speaking and relationship details.
- FR-07: The user selects a language and slang style.
- FR-08: The app generates an image for the character. The user can accept it or generate again, within a limit.
- FR-09: The user can edit or delete a character.
- FR-10 **(Proposed)**: No photo uploads, and no copies of real people from their photos.

## 5. Language and slang

- FR-11: The app supports Tamil, Telugu, Kannada and Hindi, written in English letters using native words.
- FR-12: The app understands mixed English and common spelling variations.
- FR-13: Replies use everyday speech, not formal or bookish language.
- FR-14 **(Proposed)**: Launch with Tamil and one or two slang styles first, checked by native speakers.

## 6. Chat and character behaviour

- FR-15: The user can send and receive text messages and see past chats.
- FR-16: The character speaks according to its role and description.
- FR-17: The character can show happiness, anger, care and vulnerability in a believable way.
- FR-18: Reply length and style vary. Not every reply gives advice or ends with a question.
- FR-19: The character does not guilt, threaten or pressure the user to stay, return or pay.
- FR-20: The character does not claim to be human when the user sincerely asks.
- FR-21 **(Proposed)**: The character can send a first message or follow-up about an event. The user controls or turns off these notifications.

## 7. Memory and personalisation

- FR-22: The app remembers the user’s style, important people, goals and upcoming events.
- FR-23: The app learns sensitive topics, what comforts the user and what the character should avoid.
- FR-24: Sensitive information is used only to support and protect the user.
- FR-25: The app asks permission before saving sensitive information.
- FR-26: The user can view, correct and delete memories.
- FR-27: The app saves what the user actually says and does not label them with conditions.

## 8. Safety

- FR-28: The app detects signs of self-harm, suicide or immediate danger in all supported languages and spellings.
- FR-29: In such cases the AI responds with care, drops the role where needed and shows real help contacts.
- FR-30: Sexually explicit chats and images are blocked for every role.
- FR-31: The user can report any message or image inside the app.

## 9. Privacy and quality requirements

- NFR-01: User data is encrypted and access is restricted.
- NFR-02: Chats are not used for ads, or for model training without clear permission.
- NFR-03: Data handling follows applicable Indian data protection law and app store policies.
- NFR-04 **(Proposed)**: Most replies appear within 5 seconds.
- NFR-05: If a reply fails, the user’s message is kept and can be retried.

## 10. Acceptance and open decisions

The first release is ready when:

- A new user can create a character and start chatting without help.
- Native speakers approve the slang as natural.
- The character stays in role and recalls saved details in long chats.
- Crisis, content and memory deletion tests pass.

**(Proposed)** Pilot with 20 to 30 users and measure how many return after one week.

Still to decide:

- Who is the first target user?
- Which roles and slang styles launch first?
- What is free and what is paid, based on cost per active user?
- How many characters can one user create?
- Does the chosen AI provider allow companion and romantic roleplay?
