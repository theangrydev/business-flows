---
title: HappyPath&lt;Happy, Sad&gt; sadPath(Sad)
layout: post
---
TODO: this is just a generated example

[source](https://github.com/theangrydev/business-flows/blob/master/src/main/java/io/github/theangrydev/businessflows/HappyPath.java) [usage tests](https://github.com/theangrydev/business-flows/blob/master/src/test/java/api/usage/happypath/SadPathTest.java)

Added in version 2.3.0


## Sad case happy path
```java
Sad sad = new Sad();

HappyPath<Happy, Sad> happyPath = HappyPath.sadPath(sad);

assertThat(happyPath.getSad()).isEqualTo(sad);
```
This produces a happy path biased view of an underlying sad case.

