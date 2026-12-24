# Majan Grill Orders

Android food ordering application written in Java. A customer registers, picks a dish and
sees the amount due with 5% VAT before the order is saved. The manager edits or deletes
orders and the menu.

Data is stored in a local SQLite database with three tables. One web service supplies the
exchange rate so the total can also be shown in US Dollars.

## Building

JDK 17, Android SDK 36, minimum API 24.

```
gradlew assembleDebug
gradlew testDebugUnitTest
```
