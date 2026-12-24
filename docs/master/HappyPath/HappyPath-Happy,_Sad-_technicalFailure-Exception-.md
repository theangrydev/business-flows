---
title: HappyPath&lt;Happy, Sad&gt; technicalFailure(Exception)
layout: post
---
TODO: this is just a generated example

[source](https://github.com/theangrydev/business-flows/blob/master/src/main/java/io/github/theangrydev/businessflows/HappyPath.java) [usage tests](https://github.com/theangrydev/business-flows/blob/master/src/test/java/api/usage/happypath/TechnicalFailureTest.java)

Added in version 2.3.0


## Technical failure case happy path
```java
Exception technicalFailure = new Exception();

HappyPath<Happy, Sad> happyPath = HappyPath.technicalFailure(technicalFailure);

assertThat(happyPath.getTechnicalFailure()).isEqualTo(technicalFailure);
```
This produces a happy path biased view of an underlying technical failure case.

