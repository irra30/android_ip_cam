# HomeCam: טלפון ישן כמצלמת אבטחה ביתית

אפליקציית Android קטנה. היא מזרימה את מצלמת הטלפון כ-MJPEG ברשת הביתית, וממשיכה לעבוד גם כשהמסך כבוי.

## מה יש
| כתובת | מה מחזירה |
|---|---|
| `http://<ip>:8080/` | דף צפייה בדפדפן |
| `http://<ip>:8080/video` | סטרים חי (MJPEG) |
| `http://<ip>:8080/shot.jpg` | תמונה בודדת |

- הזרמה ברקע דרך Foreground Service, כולל WakeLock ו-WifiLock
- התחברות עם שם משתמש וסיסמה (Basic Auth), אופציונלי
- בחירת רזולוציה, FPS, איכות JPEG ומצלמה קדמית או אחורית
- **חיסכון בסוללה:** כשאף אחד לא צופה בסטרים, המצלמה מקודדת רק פריים אחד בשנייה, כדי ש-`shot.jpg` יישאר עדכני

## בנייה
1. פותחים את התיקייה `HomeCam` ב-Android Studio, דרך File ואז Open.
2. ממתינים ל-Gradle sync. אם מופיעה בקשה ליצור Gradle wrapper, מאשרים.
3. מחברים טלפון עם USB debugging פעיל ולוחצים Run.

דרישות: Android 8.0 (API 26) ומעלה.

## הגדרה בטלפון
1. מגדירים שם משתמש וסיסמה (מומלץ) ולוחצים **Start streaming**.
2. לוחצים **Disable battery optimization**, בוחרים את HomeCam ומסמנים "ללא הגבלה" או "Unrestricted".
   בטלפוני Xiaomi, Huawei וסמסונג כדאי לבדוק גם את [dontkillmyapp.com](https://dontkillmyapp.com).
3. כדאי לקבוע לטלפון כתובת IP קבועה (DHCP reservation) בראוטר.
4. להשאיר את הטלפון מחובר למטען.

## חיבור ל-Home Assistant
Settings ← Devices & services ← Add integration ← **MJPEG IP Camera**:

| שדה | ערך |
|---|---|
| MJPEG URL | `http://<ip>:8080/video` |
| Still image URL | `http://<ip>:8080/shot.jpg` |
| Username / Password | אותם פרטים שהוגדרו באפליקציה |
| Verify SSL | כבוי |

אחרי זה אפשר להוסיף כרטיס Picture Entity או Picture Glance לדשבורד.

## מגבלות ידועות (MVP)
- **רק ברשת המקומית.** לגישה מבחוץ כדאי Tailscale או גישה דרך Home Assistant עצמו, ולא לפתוח פורט בראוטר.
- **HTTP בלי הצפנה.** בסדר ברשת ביתית, אבל לא באינטרנט.
- **אין אודיו, אין זיהוי תנועה ואין הקלטה.** הקלטה וזיהוי תנועה אפשר לעשות ב-Home Assistant או ב-Frigate.
- **קידוד JPEG בתוכנה.** ב-1080p/30fps טלפון ישן יתחמם. ההמלצה היא 720p ו-10 עד 15 FPS.
- **מכשירים חריגים:** בחלק מהמכשירים היצרן חוסם גישה למצלמה כשהמסך כבוי, גם עם Foreground Service.
