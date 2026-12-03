***THIS ANDROID PROJECT WAS VIBECODED*** (sorry pal)

# Persian Grade 9 Mathematics Toolkit

**A native Android mathematics toolkit for Iranian ninth-grade students, with a focus on Sampad-level mathematics.**

Developed by **Danial**.

---

\<p align="center">
&#x20; \<img src="[https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android\&logoColor=white)" />
&#x20; \<img src="[https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin\&logoColor=white)" />
&#x20; \<img src="[https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose\&logoColor=white)" />
&#x20; \<img src="[https://img.shields.io/badge/Internet-Not%20Required-success](https://img.shields.io/badge/Internet-Not%20Required-success)" />
\</p>

---

## Overview

Mathematics doesn't have to mean switching between five different applications to solve one problem.

**Persian Grade 9 Mathematics Toolkit** brings together three essential mathematical tools in one application:

- A scientific calculator
- An algebra solver
- A set and inequality visualizer

Designed specifically around the Iranian ninth-grade mathematics curriculum, the application aims to make mathematical problem-solving more accessible, convenient, and straightforward.

> [!NOTE]
> This project is particularly focused on Sampad-level mathematics.

## Features

### 01. Scientific Calculator

| Feature             | Description                                     |
| ------------------- | ----------------------------------------------- |
| Basic operations    | Addition, subtraction, multiplication, division |
| Fractions           | Exact fractional calculations                   |
| Decimal mode        | Decimal representation of results               |
| Scientific notation | Large and small number representation           |
| History             | Access previous calculations                    |

### 02. Algebra Solver

Solve algebraic expressions and equations without manually working through every step.

**Supported topics:**

- Linear equations
- Absolute value equations
- Absolute value inequalities
- Systems of equations
- Multiple variables (`x`, `y`, `z`)

**Special cases:**

- No solution
- Infinitely many solutions
- Multiple valid solutions

### 03. Set Visualizer

Turn mathematical set notation into visual representations.

**Supported features:**

- Set-builder notation
- Interval notation
- Number-line visualization
- Set union and intersection
- Absolute value inequalities

**Supported number domains:**

| Symbol | Number set       |
| :----: | ---------------- |
|    ℕ   | Natural numbers  |
|    ℤ   | Integers         |
|    ℚ   | Rational numbers |
|    ℝ   | Real numbers     |

> [!TIP]
> The visualizer distinguishes between continuous real-number intervals and discrete integer or natural-number sets.

## Design Philosophy

The application follows a minimal, functional design philosophy.

| Element         | Design                 |
| --------------- | ---------------------- |
| Primary color   | `#000000`              |
| Secondary color | `#E53935`              |
| Text            | White                  |
| Secondary text  | Neutral gray           |
| Language        | Persian                |
| Layout          | Right-to-left (RTL)    |
| Digits          | English (`1234567890`) |

Additional interface features:

- Custom mathematical keyboard
- Context-aware mathematical symbols
- Fraction and exponent templates
- Responsive Android layouts

## Technology Stack

| Technology              | Purpose                   |
| ----------------------- | ------------------------- |
| Kotlin                  | Main programming language |
| Jetpack Compose         | Native Android interface  |
| Gradle                  | Build system              |
| Local storage           | Calculation history       |
| Offline math processing | Mathematical operations   |

> [!IMPORTANT]
> This is a native Android application, not a website wrapped inside a WebView.

## Privacy & Offline Support

Privacy and accessibility are important parts of this project's design.

- No registration or account required.
- No advertisements.
- No cloud-based calculations.
- No internet connection required for mathematical operations.
- Calculation history stored locally.

## Installation

1. Navigate to the repository's **Releases** section.
2. Download the latest APK.
3. Transfer it to your Android device if necessary.
4. Open the APK and install it.

> [!WARNING]
> Android may require permission to install applications from your chosen file manager or browser.

## Building from Source

### Requirements

- Android Studio
- Android SDK
- Compatible JDK

### Build Instructions

```bash
git clone YOUR_REPOSITORY_URL
```

1. Open the cloned project in Android Studio.

2. Allow Gradle synchronization to finish.

3. Navigate to:

   `Build → Build Bundle(s) / APK(s) → Build APK(s)`

4. Wait for the build to complete.

The generated debug APK can be found at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Project Status

- [x] Native Android project
- [x] APK successfully built
- [x] APK successfully installed and tested
- [ ] Public release
- [ ] Final documentation

## Developer

**Danial**

Student developer interested in programming, mathematics, and software development.

---

## License

No license has been specified yet.

---

\<p align="center">   \<sub>Developed with Kotlin and Jetpack Compose.\</sub> \</p>
