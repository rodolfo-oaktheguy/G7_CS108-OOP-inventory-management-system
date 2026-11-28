# G7 Toy Store Inventory Management System

Final project for CS 108 (Object-Oriented Programming), Group 7.

This is an inventory system for a small toy store. The store sells action figures, board games, LEGO sets and some snacks at the counter. You can add products, update or delete them, search, record stock coming in and going out, and see reports. It also warns you when an item is running low.

## Features
- Add, view, search, update and delete products
- Stock in and stock out
- Low stock alerts
- Sort by name, price or quantity
- Summary report
- Transaction history
- Input validation so the program doesn't crash on wrong input
- Starts with 11 sample products

## Folders
- `src/model` - Product and the category classes (ActionFigure, BoardGame, BuildingSet, Snack), plus StockTransaction
- `src/inventory` - Inventory class, where all the logic is
- `src/gui` - the Swing GUI

## How to run
You need Java 17 or newer. Open the project in VS Code (with the Java extension), go to `src/gui/InventoryGUI.java` and click Run.

## Members
- Rei Nathaniel Ricamunda - model classes
- Rodolfo O. Ludovice III - inventory logic
- Laurence Adrian Atun - GUI
