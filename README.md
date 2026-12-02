Credit Card Tracker (Zorro's Debt Manager)
This JavaFX application is designed to help Zorro manage his various credit cards. 
It allows for reading card data from files, tracking interest, adding new debt, and managing current balances through an interactive interface.

Features
The application provides a comprehensive suite of tools for debt management:
1. Data Management
File Import: Automatically reads card names, amounts owed, and interest rates from a comma-separated data file.
Persistent Storage: Upon exiting, the program saves all current data back to the file, ensuring information is preserved for the next session.
Object-Oriented Design: Uses a custom CreditCard class to handle data encapsulation and interest calculations.

2. Interactive Interface
Sorted Overview: Displays all credit cards in a list box, automatically sorted alphabetically for easy navigation.
Real-time Updates: Selecting a card instantly displays the card name, amount owed, interest rate, and the specific dollar interest owed.
Transaction Handling: By double-clicking a card, you can add or subtract funds. The program prompts you with the current balance and updates the labels and list box immediately.

3. Card Operations
Add New Cards: Use the More Debt button to add new lines of credit. The system includes validation to prevent duplicate card names (case-insensitive).
Remove Cards: The Cut It Up button allows for card deletion with a safety confirmation prompt (Yes/No) to prevent accidental data loss.

Interest Calculation FormulaThe interest displayed in the labels is calculated as follows:
Interest Owed = Amount Owed X Interest


Requirements
- JDK 17 or newer
- Maven 3.8+ (JavaFX is pulled in automatically as a Maven dependency)

Running
mvn javafx:run

Use File > Open (or the "Open File..." button) and choose Assignment5.txt to load the sample data.

Shortcuts
- Cmd/Ctrl+O: open a file
- Cmd/Ctrl+S: save (Cmd/Ctrl+Shift+S: save as)
- Cmd/Ctrl+N: add a card
- Enter or double-click: record a payment or a new charge on the selected card
- Delete/Backspace: delete the selected card
- Cmd/Ctrl+Shift+D: toggle light/dark theme (your choice is remembered)

Project Layout
- src/main/java/com/creditcardtracker/App.java - entry point
- src/main/java/com/creditcardtracker/MainController.java - main window logic
- src/main/java/com/creditcardtracker/CreditCard.java - card model
- src/main/java/com/creditcardtracker/NewCardDialog.java - add-card dialog
- src/main/java/com/creditcardtracker/PaymentDialog.java - payment dialog
- src/main/java/com/creditcardtracker/Theme.java - light/dark theme and card colors
- src/main/resources/com/creditcardtracker/main-view.fxml - main window layout
- src/main/resources/com/creditcardtracker/styles.css - visual theme

The original C# Windows Forms version is available in the git history.
