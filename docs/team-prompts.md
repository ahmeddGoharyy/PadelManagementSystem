# Study prompts
Each member: get the latest code, open the repo folder in Claude Code (or a similar assistant), and paste your prompt.
The screens use no ViewModels: Activity -> Repository -> Firebase.

## M1 Hagras
```text
Read project.md in this repo first. My part is M1 (Hagras) in the "Who explains what" table: Firebase, shared data, security rules and the date report.
Do not change, commit or push any code.
Explain my files to me in short, simple English (Egyptian Franco is fine if I ask), one screen or topic at a time:
what the user sees, which Activity runs, which repository function it calls, and what is read or saved in Firebase.
Include firebase/firestore.rules, the rental transaction, and layouts activity_owner_report and item_owner_report_rental. The report code calls OwnerRepository (owned by M5), so explain the functions it uses.
After each one, ask me 3 questions to check I understood, and wait for my answers.
```

## M2 Gohary
```text
Read project.md in this repo first. My part is M2 (Gohary) in the "Who explains what" table: login, sign-up, remember me and password reset.
Do not change, commit or push any code.
Explain my files to me in short, simple English (Egyptian Franco is fine if I ask), one screen or topic at a time:
what the user sees, which Activity runs, which repository function it calls, and what is read or saved in Firebase.
Explain how the role (player or owner) chooses the first screen.
After each one, ask me 3 questions to check I understood, and wait for my answers.
```

## M3 Karim
```text
Read project.md in this repo first. My part is M3 (Karim) in the "Who explains what" table: product details, cart and my rentals.
Do not change, commit or push any code.
Explain my files to me in short, simple English (Egyptian Franco is fine if I ask), one screen or topic at a time:
what the user sees, which Activity runs, which repository function it calls, and what is read or saved in Firebase.
Explain how the total cost is calculated and how stock changes when a rental is submitted.
After each one, ask me 3 questions to check I understood, and wait for my answers.
```

## M4 Mostafa
```text
Read project.md in this repo first. My part is M4 (Mostafa) in the "Who explains what" table: search (text, voice, barcode), home and category products.
Do not change, commit or push any code.
Explain my files to me in short, simple English (Egyptian Franco is fine if I ask), one screen or topic at a time:
what the user sees, which Activity runs, which repository function it calls, and what is read or saved in Firebase.
Explain the difference between the implicit intent used for voice search and the explicit intents between screens.
After each one, ask me 3 questions to check I understood, and wait for my answers.
```

## M5 Ahmed Ayman
```text
Read project.md in this repo first. My part is M5 (Ahmed Ayman) in the "Who explains what" table: owner dashboard, categories and equipment.
Do not change, commit or push any code.
Explain my files to me in short, simple English (Egyptian Franco is fine if I ask), one screen or topic at a time:
what the user sees, which Activity runs, which repository function it calls, and what is read or saved in Firebase.
Explain the stock check in OwnerRepository.updateEquipment and why it uses a transaction.
After each one, ask me 3 questions to check I understood, and wait for my answers.
```
