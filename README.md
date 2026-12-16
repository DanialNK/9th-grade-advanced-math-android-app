***THIS ANDROID PROJECT WAS VIBECODED*** 
(sorry pal)
***این پروژه وایبکد شدست***

# ابزار ریاضی پایه نهم | Grade 9 Mathematics Toolkit

> [!IMPORTANT]
> این پروژه یک اپلیکیشن اندرویدی ریاضی است که با تمرکز بر دانش‌آموزان پایه نهم و سطح ریاضی مدارس سمپاد توسعه داده شده است.
>
> این برنامه کاملاً آفلاین است و برای استفاده از هیچ‌یک از امکانات خود به اینترنت نیاز ندارد.

**توسعه‌دهنده: Danial**

---

## فهرست مطالب

- [معرفی پروژه](#معرفی-پروژه)
- [امکانات](#امکانات)
  - [ماشین‌حساب علمی](#ماشین‌حساب-علمی)
  - [حل‌کننده جبر](#حلکننده-جبر)
  - [تجسم مجموعه‌ها](#تجسم-مجموعهها)
- [طراحی و رابط کاربری](#طراحی-و-رابط-کاربری)
- [حریم خصوصی و آفلاین بودن](#حریم-خصوصی-و-آفلاین-بودن)
- [فناوری‌ها](#فناوریها)
- [نصب](#نصب)
- [ساخت از سورس](#ساخت-از-سورس)
- [وضعیت پروژه](#وضعیت-پروژه)
- [مجوز](#مجوز)

---

## معرفی پروژه

این برنامه با هدف فراهم کردن مجموعه‌ای از ابزارهای ریاضی در یک محیط ساده، سریع و کاربردی ساخته شده است.

| ویژگی | توضیحات |
|---|---|
| پلتفرم | Android |
| زبان برنامه‌نویسی | Kotlin |
| زبان رابط کاربری | فارسی |
| نوع برنامه | ابزار آموزشی ریاضی |
| اتصال به اینترنت | کاملاً آفلاین |

---

## امکانات

### ماشین‌حساب علمی

- [x] محاسبات علمی و ریاضی
- [x] پشتیبانی از کسرها و اعداد اعشاری
- [x] نمایش نماد علمی
- [x] تاریخچه محاسبات

### حل‌کننده جبر

| قابلیت | توضیحات |
|---|---|
| معادلات خطی | حل معادلات خطی |
| دستگاه معادلات | دو و سه مجهولی |
| معادلات قدر مطلق | حل معادلات شامل قدر مطلق |
| معادلات گویا | حل معادلات شامل کسرهای جبری |
| ساده‌سازی | ساده‌سازی عبارات جبری |
| بسط | بسط عبارات چندجمله‌ای |
| تجزیه | تجزیه عبارات چندجمله‌ای |
| جایگذاری | جایگذاری مقادیر در عبارات |
| چندین جواب | پشتیبانی از پاسخ‌های متعدد |
| مراحل حل | نمایش اختیاری مراحل حل |

> [!NOTE]
> حل نامعادلات و حل معادلات درجه دوم و بالاتر پشتیبانی نمی‌شود. محاسبات بر اساس اعداد حقیقی انجام می‌شوند.

### تجسم مجموعه‌ها

- [x] نمایش مجموعه‌های ریاضی
- [x] نمایش بازه‌ها
- [x] تجسم مجموعه‌ها روی محور اعداد حقیقی
- [x] تعامل با محور اعداد حقیقی

---

## طراحی و رابط کاربری

- رابط کاربری فارسی و راست‌چین (RTL)
- استفاده از اعداد انگلیسی
- تم مشکی، قرمز و سفید
- صفحه‌بندی سازگار با اندازه‌های مختلف صفحه‌نمایش
- صفحه‌کلید ریاضی اختصاصی

---

## حریم خصوصی و آفلاین بودن

> [!IMPORTANT]
> **این برنامه برای کار کردن به اینترنت نیاز ندارد.**

- بدون نیاز به اینترنت
- بدون نیاز به ثبت‌نام یا ورود
- بدون تبلیغات
- ذخیره‌سازی محلی اطلاعات و تاریخچه
- انجام محاسبات روی دستگاه

---

## فناوری‌ها

| فناوری | کاربرد |
|---|---|
| Kotlin | زبان برنامه‌نویسی |
| Android | پلتفرم |
| Android Studio | محیط توسعه |

---

## نصب

1. وارد بخش [Releases](../../releases) مخزن شوید.
2. آخرین نسخه APK را دریافت کنید.
3. فایل APK را روی دستگاه اندرویدی خود نصب کنید.
4. برنامه را اجرا کنید.

---

## ساخت از سورس

ابتدا مخزن را دریافت کنید:

```bash
git clone [YOUR_REPOSITORY_URL](https://github.com/DanialNK/9th-grade-advanced-math-android-app)
```

سپس پروژه را در Android Studio باز کنید.

برای ساخت APK در ویندوز:

```powershell
.\gradlew.bat assembleDebug
```

مسیر فایل خروجی:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## وضعیت پروژه

| بخش | وضعیت |
|---|---|
| ماشین‌حساب علمی | تکمیل‌شده |
| حل‌کننده جبر | تکمیل‌شده |
| تجسم مجموعه‌ها | تکمیل‌شده |
| پشتیبانی آفلاین | تکمیل‌شده |
| نسخه عمومی | در انتظار انتشار |

---

## مجوز

این پروژه تحت مجوز **MIT License** منتشر شده است.

Copyright (c) 2026 Danial

برای جزئیات بیشتر فایل [LICENSE](LICENSE) را مشاهده کنید.

---

# Grade 9 Mathematics Toolkit

> [!IMPORTANT]
> A native Android mathematics application designed for Iranian ninth-grade students, with a focus on Sampad-level mathematics.
>
> **Completely offline. No internet connection is required.**

**Developed by Danial.**

---

## Table of Contents

- [Overview](#overview)
- [Features](#features)
  - [Scientific Calculator](#scientific-calculator)
  - [Algebra Solver](#algebra-solver)
  - [Set Visualizer](#set-visualizer)
- [Design and UI](#design-and-ui)
- [Privacy and Offline Functionality](#privacy-and-offline-functionality)
- [Technology Stack](#technology-stack)
- [Installation](#installation)
- [Building from Source](#building-from-source)
- [Project Status](#project-status)
- [License](#license)

---

## Overview

This project brings together several mathematical tools in one simple and accessible Android application.

| Property | Details |
|---|---|
| Platform | Android |
| Programming Language | Kotlin |
| Interface Language | Persian |
| Application Type | Educational Mathematics Toolkit |
| Internet Requirement | Fully Offline |

---

## Features

### Scientific Calculator

- [x] Scientific and mathematical calculations
- [x] Fraction and decimal support
- [x] Scientific notation
- [x] Calculation history

### Algebra Solver

| Feature | Description |
|---|---|
| Linear Equations | Solve linear equations |
| Systems of Equations | Two and three variables |
| Absolute-Value Equations | Solve equations containing absolute values |
| Rational Equations | Solve equations containing algebraic fractions |
| Simplification | Simplify algebraic expressions |
| Expansion | Expand polynomial expressions |
| Factorization | Factor polynomial expressions |
| Substitution | Substitute values into expressions |
| Multiple Solutions | Support multiple valid answers |
| Solution Steps | Optional step-by-step explanations |

> [!NOTE]
> Inequalities and quadratic or higher-degree equation solving are not supported. Calculations use real numbers only.

### Set Visualizer

- [x] Mathematical set visualization
- [x] Interval representation
- [x] Real number line visualization
- [x] Interactive real number line

---

## Design and UI

- Persian right-to-left (RTL) interface
- English numerical digits
- Black, red, and white color scheme
- Responsive layouts for different screen sizes
- Custom mathematical keyboard

---

## Privacy and Offline Functionality

> [!IMPORTANT]
> **The application does not require an internet connection to function.**

- No internet connection required
- No registration or login
- No advertisements
- Local data and history storage
- All calculations performed on-device

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Kotlin | Programming Language |
| Android | Platform |
| Android Studio | Development Environment |

---

## Installation

1. Navigate to the repository's [Releases](../../releases) section.
2. Download the latest APK.
3. Install the APK on your Android device.
4. Launch the application.

---

## Building from Source

Clone the repository:

```bash
git clone [YOUR_REPOSITORY_URL](https://github.com/DanialNK/9th-grade-advanced-math-android-app)
```

Open the project in Android Studio.

Build the APK on Windows:

```powershell
.\gradlew.bat assembleDebug
```

The generated APK can be found at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## Project Status

| Component | Status |
|---|---|
| Scientific Calculator | Completed |
| Algebra Solver | Completed |
| Set Visualizer | Completed |
| Offline Functionality | Completed |
| Public Release | Pending |

---

## License

This project is licensed under the **MIT License**.

Copyright (c) 2026 Danial

See [LICENSE](LICENSE) for details.
