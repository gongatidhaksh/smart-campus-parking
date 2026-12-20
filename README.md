# Smart Campus Parking System

This project includes a browser-based campus parking website and a Java 17 console application.

## Open the website

Open `index.html` in a browser. No server or package installation is needed. The website includes a responsive parking dashboard, live lot filters, a reservation form, a booking list, and cancellation. Reservations and lot availability persist in the browser using local storage.

The website is a front-end prototype with sample campus lot data. Its reservations are local to that browser and are not connected to the Java console application or a shared database.

## Run the Java console app

The Java 17 console application tracks available spaces, assigns a compatible space when a vehicle enters, lists active parking sessions, and calculates the fee when the vehicle leaves.

## Run

With Java 17 and Maven installed, run from this folder:

```sh
mvn package
java -cp target/classes edu.campus.parking.Main
```

The console demo starts with two car spaces, one motorcycle space, and one bicycle space. The hourly rate is ₹20. Each started hour is charged, with a one-hour minimum. Parking sessions are kept in memory and reset when the program closes.

## Menu

- View available spaces
- Park a vehicle (plate, campus member name, and type)
- Exit a vehicle and calculate its fee
- View currently parked vehicles
- View the rate

Valid vehicle types: `CAR`, `MOTORCYCLE`, `BICYCLE`.
