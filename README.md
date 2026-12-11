# Food Ordering & Delivery Assignment System - Java edition

A Java port of the C mini project (`food_ordering_system.c` + `server.c`). Both parts
run on the same data structures:

* **Console app** - `FoodOrderingSystem`: the three portals and the menu flow of the C console program,
  plus rider accept / reject and customer / admin cancel.
* **Web app** - `FoodOrderingServer`: the same pages, the same JSON API and the same look as the C site.

Nothing but the JDK is used. No Maven, no Gradle, no jar libraries. The web server is
`com.sun.net.httpserver.HttpServer`, which ships inside the JDK. Java 11 or newer.

## What is in the folder

```
src/            the Java sources (16 files, see the table below)
public/         the six HTML pages, unchanged from the C version
README.md       this file
```

## Build

Linux / Mac:

```bash
cd food-ordering-java
javac -d out src/*.java
```

Windows (cmd or PowerShell):

```bat
cd food-ordering-java
javac -d out src\*.java
```

## Run the console app

Linux / Mac:

```bash
java -cp out FoodOrderingSystem
```

Windows:

```bat
java -cp out FoodOrderingSystem
```

## Run the web app

Linux / Mac:

```bash
java -cp out FoodOrderingServer          # port 8080
java -cp out FoodOrderingServer 9000     # any port you like
PORT=9000 java -cp out FoodOrderingServer
```

Windows:

```bat
java -cp out FoodOrderingServer
java -cp out FoodOrderingServer 9000
set PORT=9000 && java -cp out FoodOrderingServer
```

Then open <http://localhost:8080>. The pages are read from `public/`, so run the
command from the project folder (no copy step like the C version needed).

## Where each data structure lives

| Structure | Class | What it does |
| --- | --- | --- |
| Binary Search Tree | `MenuCatalog`, `MenuItem` | menu catalog: insert, search, inorder traversal (prints sorted by Item ID) |
| Singly linked list | `Cart`, `CartItem` | customer cart lines, walked from head to tail |
| Stack (LIFO) | `Cart` (`UndoNode`) | undo: every add pushes, undo pops and reverses the quantity |
| Min-heap | `OrderHeap` | pending orders by `priority_score` (VIP 100+arrival, regular 1000+arrival); supports removing an order from the middle and re-heapifying |
| Hash table (linear probing) | `OrderTable` | order lookup by ID, 23 buckets, counts probes |
| Doubly linked list | `DeliveredHistory`, `HistoryNode` | delivered / cancelled / rejected history, forward and reverse traversal |
| Weighted graph + Dijkstra | `CityGraph` | 6 city zones, shortest km from the kitchen hub, used to pick the nearest rider |
| Shared state | `FoodSystem` | all operations on the structures, used by both apps |
| JSON | `Json` | small parser and writer, no library |
| Entry points | `FoodOrderingSystem`, `FoodOrderingServer` | console and web |

## HTTP API (identical to the C server)

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/` `/user` `/admin` `/agents` `/privacy` `/terms` | pages |
| GET | `/health` | `{"status":"ok"}` |
| GET | `/api/menu` | BST inorder catalog |
| POST | `/api/menu` | add a dish (BST insert) |
| GET | `/api/cart` | cart lines, subtotal, can_undo |
| POST | `/api/cart/add` | `{"id":105,"quantity":2}` |
| POST | `/api/cart/undo` | pop the undo stack |
| POST | `/api/orders` | place the cart as an order |
| POST | `/api/orders/cancel` | `{"order_id":1001,"cancelled_by":"customer"|"admin"}` |
| GET | `/api/orders/track?id=1001` | hash lookup, returns probes and bucket |
| GET | `/api/agents/state` | pending queue, in-transit trips, fleet, hub distances |
| POST | `/api/agents/dispatch` | stage 1: nearest rider gets the top of the heap |
| POST | `/api/agents/deliver` | stage 2: rider confirms delivery |
| POST | `/api/agents/reject` | rider sends the order back to the queue |
| GET | `/api/admin/history?reverse=0|1` | DLL forward / reverse |
| POST | `/api/reset` | reset the session |

## Two notes

1. The C web version has no separate "accept" step: dispatching an order assigns the
   rider outright and the order is `OUT_FOR_DELIVERY` immediately. The console version
   adds **Rider Accepts an Assigned Trip** as a confirmation step on top of that, so the
   console shows accept, reject and deliver. It is console only, so the JSON API and the
   pages behave exactly as before.
2. `FoodOrderingServer` runs the handlers on one thread, like the serial C server, so the
   shared structures are never touched by two requests at once.
