[![Maven Central](https://img.shields.io/maven-central/v/io.github.theangrydev/business-flows.svg)](https://mvnrepository.com/artifact/io.github.theangrydev/business-flows)

[![Build](https://github.com/theangrydev/business-flows/actions/workflows/build.yml/badge.svg?branch=master)](https://github.com/theangrydev/business-flows/actions/workflows/build.yml)
[![codecov](https://codecov.io/gh/theangrydev/business-flows/branch/master/graph/badge.svg)](https://codecov.io/gh/theangrydev/business-flows)

# Business Flows

A small Java library for code that can go right, go wrong for a reason you expect, or break. You write the steps in order, and say once what happens at each ending. It combines the Try monad and the Either monad, and it brings in no other libraries.

[What it looks like](#what-does-it-look-like) | [When to use it](#when-should-i-use-it) | [How to get it](#how-to-get-it) | [Examples](#examples) | [Which method?](#which-method-do-i-want) | [Good to know](#good-to-know) | [Releases](#releases)

## What does it look like?
Take a page that pays for an order. It can end in three ways:

* **Happy**: the order is paid
* **Sad**: there is no such order, or the card is declined. That is normal, and the customer needs to know why
* **Technical failure**: the database is offline, and nobody planned for it

```mermaid
flowchart LR
    find[findOrder] --> pay[pay] --> happy([Paid: receipt 123])
    find -. sad .-> sad([Sorry: there is no order 123])
    pay -. sad .-> declined([Sorry: card declined])
    find -. failure .-> failure([Something went wrong])
    pay -. failure .-> failure
```

In plain Java, an order that cannot be found is a null, a declined card is an exception, and a real failure is also an exception:
<!-- test: io/github/theangrydev/businessflows/ReadmeExampleTest.java -->
```java
public String orderPage(String orderId) {
    try {
        Order order = findOrder(orderId);
        if (order == null) {
            return "Sorry: there is no order " + orderId;
        }
        return "Paid: " + pay(order);
    } catch (CardDeclinedException e) {
        return "Sorry: " + e.getMessage();
    } catch (Exception e) {
        return "Something went wrong";
    }
}
```
With business-flows, `findOrder` and `pay` each return a `HappyPath` that is either happy or sad with a reason. `pay` only runs if the order was found, and the three endings are in one place:
<!-- test: io/github/theangrydev/businessflows/ReadmeExampleTest.java -->
```java
public String orderPage(String orderId) {
    return HappyPath.happyPathAttempt(() -> findOrder(orderId))
        .then(order -> pay(order))
        .join(
            receipt -> "Paid: " + receipt,
            reason -> "Sorry: " + reason,
            technicalFailure -> "Something went wrong");
}
```

## When should I use it?
When a step can fail for reasons that your users or callers should hear about: a form that isn't valid, an item that is out of stock, a customer they may not see.

This is the "two track" model that Scott Wlaschin describes in [Railway Oriented Programming](https://fsharpforfunandprofit.com/rop), which this library owes a lot to. This library has 3 tracks instead of 2; the third is supposed to be reserved for "stuff that is never supposed to happen" in the form of uncaught exceptions.

### When should I not use it?
There is no point in using this if your flows are "all or nothing". If there are no expected sad paths and all failures are exceptional circumstances, then this is not a good fit. The Try monad is a better fit. You could use e.g. [better-java-monads](https://github.com/jasongoodwin/better-java-monads/blob/master/src/main/java/com/jasongoodwin/monads/Try.java) instead.

## How to get it?
```xml
<dependency>
    <groupId>io.github.theangrydev</groupId>
    <artifactId>business-flows</artifactId>
    <version>11.1.0</version>
</dependency>
```
Version 11 needs Java 17 or later. For Java 8 to 16, use version 10.3.0.

## Examples
Every piece of Java on this page is taken from a test that runs in every build. The examples below are in [src/test/java/api/examples](src/test/java/api/examples), with everything they need around them.

The classes are all in the package `io.github.theangrydev.businessflows`. A method with no class in front of it is either part of the example or one of these static imports: `success` and `failure` from `PotentialFailure`, `fromOptional` from `HappyPath`, `validators` from `ValidationPath`, and `toEndings` from `FlowCollectors`.

### Check a sign-up form and report every problem at once
All the validators in a round run, so the user sees the whole list. The second round, which might need a database, only runs if the first one passes. If a validator throws, the whole result is a technical failure.
<!-- test: api/examples/SignUpExampleTest.java -->
```java
String submit(SignUp form) {
    return ValidationPath.validateAll(form, this::hasAName, this::hasAnEmail, this::isAnAdult)
        .validateAll(validators(this::emailIsFree))
        .join(
            valid -> "Welcome, " + valid.name(),
            problems -> "Please fix: " + String.join(", ", problems),
            technicalFailure -> "Something went wrong, please try again");
}

private PotentialFailure<String> hasAName(SignUp form) {
    return form.name().isBlank() ? failure("name is empty") : success();
}
```
An empty form gives "Please fix: name is empty, email is not valid, you must be 18 or over".

### Build an object from parts that can each be wrong
Each part is a flow of its own, with its own type. `combine` makes the booking if they are all happy, and otherwise keeps every reason. If one of them is a technical failure, so is the result, without the reasons.
<!-- test: api/examples/BookingExampleTest.java -->
```java
HappyPath<Booking, List<String>> read(String name, String day, String guests) {
    return HappyPath.combine(name(name), day(day), guests(guests), Booking::new);
}

private HappyPath<String, String> name(String text) {
    return HappyPath.<String, String>happyPath(text)
        .ensure(name -> !name.isBlank(), name -> "name is empty");
}

private HappyPath<LocalDate, String> day(String text) {
    return HappyPath.happyAttempt(() -> LocalDate.parse(text), failure -> text + " is not a date");
}
```
A form with no name, the day "Monday" and 9 guests gives "name is empty", "Monday is not a date" and "no table for 9".

### Take a payment, step by step
Here the first refusal stops the flow. The sad side is an enum, so that callers can tell the refusals apart. The email is only sent after a successful charge. `peek` is a step like any other: if sending the email threw, the paid order would end as a technical failure, so catch the exception inside `peek` if that isn't what you want.
<!-- test: api/examples/CheckoutExampleTest.java -->
```java
HappyPath<Receipt, Refusal> buy(Basket basket) {
    return HappyPath.<Basket, Refusal>happyPath(basket)
        .attempt(this::isNotEmpty)
        .attempt(this::isInStock)
        .then(this::charge)
        .peek(receipt -> emails.add("You bought " + receipt.item()));
}

private PotentialFailure<Refusal> isNotEmpty(Basket basket) {
    return basket.quantity() > 0 ? success() : failure(Refusal.BASKET_IS_EMPTY);
}
```

### Use a value from an earlier step
Each step is given the result of the one before it. If a later step needs more than that, put it inside, where the earlier value still has a name.
<!-- test: api/examples/SeatExampleTest.java -->
```java
HappyPath<Ticket, String> buy(String seat, String card) {
    return reserve(seat)
        .then(reservation -> pay(card, reservation.price())
            .map(receipt -> new Ticket(reservation.seat(), receipt)));
}
```

### Join steps that give different kinds of reasons
All the steps of one flow share a sad type. Here `town` gives an enum and `courier` gives a record, so each is turned into the text that the customer will see.
<!-- test: api/examples/DeliveryExampleTest.java -->
```java
HappyPath<Integer, String> price(String postcode, int kilos) {
    return town(postcode)
        .ifSad().map(problem -> "we don't know that postcode").ifHappy()
        .then(town -> courier(town, kilos)
            .ifSad().map(tooHeavy -> "the limit is " + tooHeavy.limit() + " kg").ifHappy());
}
```

### Turn each ending into an HTTP response
The sad side can be the response itself. A lost database connection becomes a 500 without a try and catch.
<!-- test: api/examples/CustomerEndpointExampleTest.java -->
```java
Response get(String id, String user) {
    return HappyPath.happyPathAttempt(() -> fromOptional(customers.find(id), () -> new Response(404, "No such customer")))
        .ensure(customer -> customer.owner().equals(user), customer -> new Response(403, "Not your customer"))
        .join(
            customer -> new Response(200, customer.name()),
            refusal -> refusal,
            technicalFailure -> new Response(500, "Please try again later"));
}
```

### Fall back when a service is down
`ifTechnicalFailure` looks at the same flow from the failure's side. If the service answers, the last two steps do nothing.
<!-- test: api/examples/ExchangeRateExampleTest.java -->
```java
HappyPath<Double, String> rate(String currency) {
    return HappyPath.<Double, String>happyAttempt(() -> service.latest(currency))
        .ifTechnicalFailure()
        .peek(failure -> log.add("Using yesterday's rate: " + failure.getMessage()))
        .recover(failure -> yesterday.get(currency));
}
```

### Try one server after another
Each `recover` only runs if everything before it failed.
<!-- test: api/examples/DownloadExampleTest.java -->
```java
HappyPath<String, String> download(String file) {
    return HappyPath.<String, String>happyAttempt(() -> main.fetch(file))
        .ifTechnicalFailure().recover(failure -> mirror.fetch(file))
        .ifTechnicalFailure().recover(failure -> archive.fetch(file));
}
```
If all three are down, the flow ends with the exception from the archive. From 11.2.0 the earlier ones are kept as suppressed exceptions, so the stack trace shows all three.

### Recover from some sad endings, but not all
An expired session is renewed. A banned user stays banned.
<!-- test: api/examples/SessionExampleTest.java -->
```java
HappyPath<Session, Problem> resume(String token) {
    return open(token)
        .ifSad()
        .then(problem -> problem == Problem.EXPIRED ? renew(token) : HappyPath.sadPath(problem))
        .ifHappy();
}
```

### Wrap an old method that throws
You don't have to change the old code. Name the exceptions that you expect, and they become sad. Any other exception is still a technical failure.
<!-- test: api/examples/OldGatewayExampleTest.java -->
```java
HappyPath<String, Refusal> charge(String card) {
    return HappyPath.<String, Refusal>happyAttempt(() -> oldGateway.charge(card))
        .ifTechnicalFailure().mapToSadPath(CardDeclinedException.class, declined -> Refusal.CARD_DECLINED)
        .ifTechnicalFailure().mapToSadPath(CardExpiredException.class, expired -> Refusal.CARD_EXPIRED)
        .ifHappy();
}
```

### Roll back a transaction
Most transactions, such as Spring's `@Transactional`, only roll back if an exception comes out. A flow doesn't throw, so a sad one or a failed one would be committed. End it inside the transaction with `joinOrThrow`, which throws the technical failure, and throw something for the sad ending yourself.
<!-- test: api/examples/TransferExampleTest.java -->
```java
String transfer(int amount, String from, String to) throws Exception {
    return database.inTransaction(() ->
        withdraw(amount, from)
            .then(money -> deposit(money, to))
            .joinOrThrow(
                receipt -> receipt,
                reason -> {throw new TransferRefusedException(reason);}));
}
```
Spring also needs `@Transactional(rollbackFor = Exception.class)`, because it commits after a checked exception unless you say otherwise.

### Import a file without stopping at a bad line
Each line is a flow, and `toEndings` sorts them into three lists: `happy()` has the products, `sad()` has the lines to correct, and `technicalFailures()` has anything that broke.
<!-- test: api/examples/ImportExampleTest.java -->
```java
Endings<Product, String> run(List<String> lines) {
    return lines.stream()
        .map(this::parse)
        .collect(toEndings());
}

private HappyPath<Product, String> parse(String line) {
    String[] columns = line.split(",", -1);
    if (columns.length != 2) {
        return HappyPath.sadPath(line + ": expected a name and a price");
    }
    return HappyPath.happyAttempt(
        () -> new Product(columns[0], Integer.parseInt(columns[1])),
        failure -> line + ": the price is not a number");
}
```
To import all the lines or none, collect with `toHappyPath` instead. It is happy with every product, or sad with every reason. If something broke, it is a technical failure, without the reasons.

### Test a flow
`getHappy`, `getSad` and `getTechnicalFailure` throw if the flow ended another way, and the message says how it did end.
<!-- test: api/examples/CheckoutExampleTest.java -->
```java
HappyPath<Receipt, Refusal> purchase = checkout.buy(new Basket("teapot", 2, "declined"));

assertThat(purchase.getSad()).isEqualTo(Refusal.CARD_DECLINED);
```

### In other projects
* [DogShelter](https://github.com/tjheslin1/DogFoster/blob/master/src/main/java/io/github/tjheslin1/DogShelter.java) (thanks [@tjheslin1](https://github.com/tjheslin1))
* [railway-prog-examples](https://github.com/hanfak/railway-prog-examples) (thanks [@hanfak](https://github.com/hanfak))

## Which method do I want?
| I want to | Use |
|---|---|
| Start with a value I already have | `HappyPath.happyPath(value)` |
| Start with code that might throw | `HappyPath.happyAttempt(() -> ...)` |
| Start with code that returns a flow and might throw | `HappyPath.happyPathAttempt(() -> ...)` |
| Start with an `Optional` | `HappyPath.fromOptional(optional, () -> ...)` * |
| Start with several flows, and make one object from them | `HappyPath.combine` * |
| Change the value | `map` |
| Run a step that returns a flow of its own | `then` |
| Check a condition | `ensure` * |
| Run a check that returns a `PotentialFailure` | `attempt`, or `attemptAll` for a list |
| Collect every problem with an object, not just the first | `ValidationPath.validateAll` |
| Do something on the side, such as logging | `peek` |
| Work on the sad side or the failure instead | `ifSad()`, `ifTechnicalFailure()` |
| Get back to happy | `recover`, after one of those two |
| Handle one type of exception and leave the rest | `ifTechnicalFailure().recover(IOException.class, ...)` or `.mapToSadPath(IOException.class, ...)` * |
| End with a result | `join` |
| End without a result | `consume` |
| End a stream of flows | `.collect(toEndings())` or `.collect(toHappyPath())` * |

\* From version 11.1.0. These are marked `BETA`, so they could still change.

If a step throws, the flow becomes a technical failure at that step, and the steps after it are skipped. From 11.0.0 the same goes for a step that returns null.

## Good to know
* **The steps run straight away**, on the same thread. Nothing waits for `join`.
* **Only an `Exception` is caught.** An `Error`, such as an `OutOfMemoryError` or a failed `assert`, goes straight through.
* **The happy and sad functions of `join` and `consume` are covered too.** If one of them throws, the technical failure one runs, although the flow itself was happy or sad. So keep the work in the steps, and only build the result at the end.
* **A step is only undone if you undo it.** If the second step fails, whatever the first one saved is still saved. See [Roll back a transaction](#roll-back-a-transaction).
* **Sometimes Java can't work out the types.** `HappyPath.happyPath(basket)` says nothing about the sad type, so a step after it may not compile, with a message about `Object`. Name the types at the start: `HappyPath.<Basket, Refusal>happyPath(basket)`.

### Where did my exception go?
A flow holds on to the exceptions it catches, so one that nobody ends can hide them. From 11.1.0 every exception that a flow catches is also logged at debug level, which is off by default. To see them, turn on debug for the logger `io.github.theangrydev.businessflows`. It uses Java's own `System.Logger`, so the messages go wherever your application sends those. If you use Java's own logging, debug is called `FINE`, and the `ConsoleHandler` has a level of its own that must be `FINE` too.

This includes exceptions that the flow then recovers from, and their messages may contain personal data.

## Releases
The versioning scheme follows [Semantic Versioning 2.0.0](http://semver.org/), to help you identify non backwards-compatible changes when you are upgrading.

### 11.2.0
Fixes for exceptions that went missing or came out of a flow that should have caught them. Code that uses 11.1.0 doesn't need to change.
* If the code that handles a technical failure throws as well, the flow still ends with the new exception, and now keeps the first one as a suppressed exception of it. This covers `recover`, `mapToSadPath`, `map`, `then` and `peek` on `TechnicalFailure`, and the failure mapping given to `HappyPath.happyAttempt`. An exception that was made with suppression turned off can't hold it
* So that these can't fill the memory, an exception that has 100 suppressed ones is given no more, which matters if you keep one in a constant and throw it again and again. When you recover in a loop and it fails every time, the history starts again after 100
* When `get`, `getHappy` or `getSad` throws because the flow is a technical failure, that failure is now the cause of the exception, so you can see where it came from
* A null flow given to `HappyPath.combine`, `toEndings` or `toHappyPath`, and a null list given to `attemptAll`, are now technical failures. They used to throw a `NullPointerException` out of the flow
* Collecting the same failed flows again with `toHappyPath` or `combine` no longer adds the same suppressed exceptions again, and a technical failure that has no exception no longer makes them throw
* `TechnicalFailure.then` can return any view of a flow, such as a `HappyPath`, and `HappyPath.ensure` accepts a condition about a super type. The only code that has to change is a class of your own that implements `TechnicalFailure` or overrides `ensure`: copy the new parameter type

### 11.1.0
Everything here is new, and nothing that was there before has changed. The new methods and types are marked `BETA`, so they could still change.
* `FlowCollectors.toEndings` and `FlowCollectors.toHappyPath` collect a stream of flows, either sorted by how they ended or into one flow
* `HappyPath.combine` makes one object from 2 to 5 flows of different types, or keeps every reason why it can't
* `HappyPath.fromOptional` starts a flow that is sad if the `Optional` is empty
* `HappyPath.ensure` checks a condition, with the reason to give if it isn't true
* `TechnicalFailure.recover` and `TechnicalFailure.mapToSadPath` can handle one type of exception and leave the rest as they are
* Every exception that a flow catches is logged at debug level, which is off by default

### 11.0.0
* Java 17 is now the oldest version supported. Version 10.3.0 still works with Java 8
* A step that returns null is now a technical failure at that step, with a message that says which step it was, e.g. `The mapping given to 'map' returned null`. Before, `map(x -> null)` looked happy until `isHappy` or `toOptional` threw a `NullPointerException`. This is a breaking change if you relied on joining a null
* When a step throws an `InterruptedException`, the thread is now left interrupted, so that the code further up can still find out that it was asked to stop. The result is a technical failure, as before
* Added a `consume` method without a technical failure consumer, which throws an `IllegalStateException` instead, like the `join` method without a technical failure joiner (closes [#21](https://github.com/theangrydev/business-flows/issues/21))
* `Mapping.identity()` can now also map to a super type, e.g. `Mapping<Integer, Number>`. If you name its type yourself, as in `Mapping.<String>identity()`, take the `<String>` out
* If you compile with [Error Prone](https://errorprone.info), it now reports an error when a flow is left without an ending, e.g. when `peek` is the last call, because a failure would go unnoticed. End the flow with `join`, `consume` or `throwIt` (closes [#9](https://github.com/theangrydev/business-flows/issues/9))

### 10.3.0
* Added `BusinessFlow.isTechnicalFailure` method to complement the existing `isHappy` and `isSad` methods
* Added `BusinessFlow.getTechnicalFailure` method to complement the existing `getHappy` and `getSad` methods

### 10.2.0
* Starting to document the API with some new annotations `@ApiFeature`, which describes `ApiFeatureStability` for a version in the `ApiVersionHistory`. These features are EXPERIMENTAL and may be removed at any time

### 10.1.1 to 10.1.12
* Experimenting with the release process and generating documentation, no functional changes

### 10.1.0
* `HappyPath.happyPathAttempt` now accepts any `BusinessFlow`, not just a `HappyPath`, which is useful when you have a collaborator that returns a `BusinessFlow` that is not a `HappyPath` view (closes [#13](https://github.com/theangrydev/business-flows/issues/13))

### 10.0.0
* This release picks up where 8.3.0 left off, just reverting the version 9.0.0 and 9.1.0 changes

### 9.0.0 and 9.1.0
* These releases were a failed attempt to remove the `HappyPath.happyAttempt` method that takes an `Attempt<Happy>` parameter (see [#12](https://github.com/theangrydev/business-flows/issues/12))

### 8.3.0
* Add methods `consume` and `consumeOrThrow` to end a flow by performing some action that ends in a void (closes [#8](https://github.com/theangrydev/business-flows/issues/8))

### 8.2.0
* Add methods to help with multiple return style: `isHappy`, `isSad`, `getHappy` and `getSad` (closes [#10](https://github.com/theangrydev/business-flows/issues/10))

### 8.1.1
* `throwItAsARuntimeException` and `throwIt` should not be void (closes [#5](https://github.com/theangrydev/business-flows/issues/5))

### 8.0.0
* Removed the `Bias` parameter from `BusinessFlow` to make it more viable to use as an unbiased return type, instead of having to wildcard the types as `<Happy, Sad, ?>`. This is a breaking change.
* Made the `then` methods accept `? extends BusinessFlow`.

### 7.6.0
* Exposed some methods on `PotentialFailure` to make it easier to test when it is the return type of a method. This involved extracting a `WithOptional` interface that is used by `PotentialFailure` and `BusinessFlow`.

### 7.5.0
* Added helper method `HappyPath.actions` that turns an array of `ActionThatMightFail` into a list. This is a workaround for the fact that interfaces can't have `@SafeVarargs` and so some methods accept a list when they would ideally accept varargs

### 7.4.0
* Added `HappyPath.attemptAll` convenience method that is equivalent to multiple chained `attempt` calls

### 7.3.0
* Added method `TechnicalFailure.throwItAsARuntimeException` that will throw a `RuntimeException` if the business case is a technical failure

### 7.2.0
* Added method `TechnicalFailure.throwIt` that will throw an `Exception` if the business case is a technical failure

### 7.0.0
* Changed `Validator` so that it produces just one failure not a list of failures
* `FieldValidator` now adapts just one `Validator` not a list of them to match the `Validator` change
* Renamed `ValidationPath` methods from `validate*` to `validateAll*` to make it clear that they run all the validators not just until the first failure 

### 6.2.0
* `TechnicalFailureCase.toString` now includes the stack trace

### 6.1.0
* Added method `BusinessCase.toPotentialFailure` that turns a `BusinessCase` into a `PotentialFailure`

### 6.0.0
* `ValidationPath` now has a `SadAggregate` type parameter that defaults to `List<Sad>` and can be used to map validation errors into an aggregate. There are corresponding `validateInto` methods in `ValidationPath` that allow specifying a `Mapping` to a `SadAggregate` and `validate` methods that default to `List<Sad>`. This change is not backwards compatible

### 5.1.2
* Helper methods for `FieldValidator` to cope with the case that a common field name should be passed to validators so they can use the name in the validation message

### 5.0.0
* Validation revamp. Helper `FieldValidator` for field validation, a new `Validator` type, `PotentialFailure.failures` helper method and `ValidationPath` helper methods. This change is not backwards compatible

### 4.0.3
* Updated javadoc and license headers

### 4.0.1
* Inline methods to make debugging easier (closes [#1](https://github.com/theangrydev/business-flows/issues/1))
* Removed varargs methods from `ValidationPath`. This change is not backwards compatible
* Removed `andThen` methods from `Attempt` and `Mapping`. This change is not backwards compatible

### 3.1.1
* Optimized overrides for `ifHappy` etc (closes [#2](https://github.com/theangrydev/business-flows/issues/2))

### 3.1.0
* Allow `? extends ActionThatMightFail<Happy, Sad>` in the `ValidationPath`

### 3.0.2
* Made `PotentialFailure.toHappyPath` package private since it is only supposed to be used internally

### 3.0.1
* License headers updated

### 3.0.0
* Using a new class `PotentialFailure` to represent the result of an `ActionThatMightFail` instead of an `Optional`. This change is not backwards compatible 

### 2.7.1
* Updated javadoc

### 2.7.0
* If a technical failure occurs while joining to happy or sad, it is joined to a technical failure instead

### 2.6.0
* Unchecked version of `join` with only happy and sad joiners has taken the `join` name. The checked version is called `joinOrThrow` now

### 2.5.0
* Recovery methods no longer need to be e.g. `exception -> sad`, they can choose to ignore the parameter and just supply a value, e.g. `() -> sad`

### 2.4.0
* Added `HappyPath.happyPathAttempt` to cover the case where the entry point to a flow is a method that could e.g. return either `HappyPath.happyPath` or `SadPath.sadPath` and may also throw an uncaught exception

### 2.3.0
* Made all the static factory methods for `HappyPath`, `SadPath` and `TechnicalFailure` public so that it is possible to do e.g. `HappyPath.sadPath(sad)` to get a happy biased view of a sad path without having to do `SadPath.sadPath(sad).ifHappy()`

### 2.2.0
* Updated javadoc

### 2.1.0
* `HappyAttempt` now has an exception to technical failure factory method and an exception to sad path factory method

### 2.0.0
* Switched order from `<Sad, Happy>` to `<Happy, Sad>` because it is more intuitive to users. This change is not backwards compatible

### 1.1.0
* Added another `join` method in which you can omit the technical failure mapping and allow it to be thrown as an `Exception`
* Reduced visibility of methods that should have been `private`

### 1.0.1
* Changed `orElseThrow` so that it throws `X extends Exception` rather than `X extends Throwable`
* Changed `get` failure message wording

### 1.0.0
* Initial stab at Business Flows
