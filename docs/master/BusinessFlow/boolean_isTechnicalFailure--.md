---
title: boolean isTechnicalFailure()
layout: post
---
TODO: this is just a generated example

[source](https://github.com/theangrydev/business-flows/blob/master/src/main/java/io/github/theangrydev/businessflows/BusinessFlow.java) [usage tests](https://github.com/theangrydev/business-flows/blob/master/src/test/java/api/usage/businessflow/IsTechnicalFailureTest.java)

Added in version 10.3.0


## Returns true for technical failure
```java
TechnicalFailure<Happy, Sad> technicalFailure = TechnicalFailure.technicalFailure(new Exception());

assertThat(technicalFailure.isTechnicalFailure()).isTrue();
```

## Returns false for non technical failure
```java
HappyPath<Happy, Sad> happyPath = HappyPath.happyPath(new Happy());

assertThat(happyPath.isTechnicalFailure()).isFalse();
```

