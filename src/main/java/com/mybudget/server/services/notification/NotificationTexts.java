package com.mybudget.server.services.notification;

import com.mybudget.server.modules.enums.NotificationType;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

// The text of a push notification on the phone, in the user's language (ar, en, sv).
// The same words as the app (notifications.text.* in the translation files): the phone shows
// it while the app is closed, so the server writes it. Pure, no database.
public final class NotificationTexts {

    public record Text(String title, String body) {
    }

    private static final Map<String, Map<String, String>> TEXTS = Map.of(
            "en", Map.ofEntries(
                    Map.entry("SCHEDULE_DONE", "Schedule “{name}” ran: {money}"),
                    Map.entry("SCHEDULE_TOMORROW", "Tomorrow, schedule “{name}” runs: {money}"),
                    Map.entry("SCHEDULE_FAILED", "Schedule “{name}” could not run. Open it to check it."),
                    Map.entry("SCHEDULE_SKIPPED", "Schedule “{name}” did not run because your subscription has ended."),
                    Map.entry("SCHEDULE_STOPPED", "Schedule “{name}” was stopped: its account or debt no longer exists."),
                    Map.entry("DEBT_FINISHED", "Schedule “{name}” paid the last of the debt, and its work is done."),
                    Map.entry("SUBSCRIPTION_ENDING", "Your subscription ends in {days} ({date})."),
                    Map.entry("SUBSCRIPTION_ENDED", "Your subscription ended on {date}. Renew it to keep full access."),
                    Map.entry("PASSWORD_CHANGED", "Your password was changed. If it was not you, change it now."),
                    Map.entry("CLIENT_PAYMENT_DUE", "Tomorrow {name} ({project}) should pay: {money}. Send a reminder?"),
                    Map.entry("CLIENT_PAYMENT_LATE", "{name} ({project}) did not pay on time: {money} still due."),
                    Map.entry("WORKER_MESSAGE", "{name} wrote to you about the project “{project}”."),
                    Map.entry("WORKER_OBJECTION", "{name} objected to a day or a payment in the project “{project}”."),
                    Map.entry("PROJECT_REPLY", "The project “{project}” answered your message."),
                    Map.entry("OBJECTION_RESOLVED", "Your objection in the project “{project}” was resolved."),
                    Map.entry("ACCOUNT_LOCKED", "Logging in was locked for {minutes} min after wrong passwords. If it was not you, change your password."),
                    Map.entry("UNKNOWN", "New notification"),
                    Map.entry("INCOMSE", "income"), Map.entry("EXPENSE", "expense"),
                    Map.entry("TRANSFER", "transfer"), Map.entry("DEBT_PAYMENT", "debt payment")),
            "ar", Map.ofEntries(
                    Map.entry("SCHEDULE_DONE", "نُفّذ الجدول «{name}»: {money}"),
                    Map.entry("SCHEDULE_TOMORROW", "غداً يُنفَّذ الجدول «{name}»: {money}"),
                    Map.entry("SCHEDULE_FAILED", "تعذّر تنفيذ الجدول «{name}». افتحه لتتحقق منه."),
                    Map.entry("SCHEDULE_SKIPPED", "لم يُنفَّذ الجدول «{name}» لأن اشتراكك انتهى."),
                    Map.entry("SCHEDULE_STOPPED", "أُوقف الجدول «{name}» لأن حسابه أو دينه لم يعد موجوداً."),
                    Map.entry("DEBT_FINISHED", "سدّد الجدول «{name}» آخر الدين، وانتهى عمله."),
                    Map.entry("SUBSCRIPTION_ENDING", "{days} على نهاية اشتراكك ({date})."),
                    Map.entry("SUBSCRIPTION_ENDED", "انتهى اشتراكك في {date}. جدّده لتبقى كل الميزات متاحة."),
                    Map.entry("PASSWORD_CHANGED", "تم تغيير كلمة السر. إن لم تكن أنت، غيّرها الآن."),
                    Map.entry("CLIENT_PAYMENT_DUE", "غداً موعد دفعة {name} ({project}): {money}. هل ترسل له تذكيراً؟"),
                    Map.entry("CLIENT_PAYMENT_LATE", "لم يدفع {name} ({project}) في موعده: باقٍ عليه {money}."),
                    Map.entry("WORKER_MESSAGE", "كتب لك {name} بخصوص مشروع «{project}»."),
                    Map.entry("WORKER_OBJECTION", "اعترض {name} على يوم أو دفعة في مشروع «{project}»."),
                    Map.entry("PROJECT_REPLY", "ردّ مشروع «{project}» على رسالتك."),
                    Map.entry("OBJECTION_RESOLVED", "تمت معالجة اعتراضك في مشروع «{project}»."),
                    Map.entry("ACCOUNT_LOCKED", "قُفل الدخول إلى حسابك {minutes} دقيقة بعد كلمات سر خاطئة. إن لم تكن أنت، غيّر كلمة السر."),
                    Map.entry("UNKNOWN", "إشعار جديد"),
                    Map.entry("INCOMSE", "دخل"), Map.entry("EXPENSE", "مصروف"),
                    Map.entry("TRANSFER", "تحويل"), Map.entry("DEBT_PAYMENT", "دفعة دين")),
            "sv", Map.ofEntries(
                    Map.entry("SCHEDULE_DONE", "Schemat ”{name}” kördes: {money}"),
                    Map.entry("SCHEDULE_TOMORROW", "I morgon körs schemat ”{name}”: {money}"),
                    Map.entry("SCHEDULE_FAILED", "Schemat ”{name}” kunde inte köras. Öppna det och kontrollera."),
                    Map.entry("SCHEDULE_SKIPPED", "Schemat ”{name}” kördes inte eftersom ditt abonnemang har gått ut."),
                    Map.entry("SCHEDULE_STOPPED", "Schemat ”{name}” stoppades: dess konto eller skuld finns inte längre."),
                    Map.entry("DEBT_FINISHED", "Schemat ”{name}” betalade det sista av skulden och är klart."),
                    Map.entry("SUBSCRIPTION_ENDING", "Ditt abonnemang slutar om {days} ({date})."),
                    Map.entry("SUBSCRIPTION_ENDED", "Ditt abonnemang gick ut {date}. Förnya för full åtkomst."),
                    Map.entry("PASSWORD_CHANGED", "Ditt lösenord har ändrats. Om det inte var du, ändra det nu."),
                    Map.entry("CLIENT_PAYMENT_DUE", "I morgon ska {name} ({project}) betala: {money}. Skicka en påminnelse?"),
                    Map.entry("CLIENT_PAYMENT_LATE", "{name} ({project}) betalade inte i tid: {money} kvar att betala."),
                    Map.entry("WORKER_MESSAGE", "{name} skrev till dig om projektet ”{project}”."),
                    Map.entry("WORKER_OBJECTION", "{name} invände mot en dag eller en betalning i projektet ”{project}”."),
                    Map.entry("PROJECT_REPLY", "Projektet ”{project}” svarade på ditt meddelande."),
                    Map.entry("OBJECTION_RESOLVED", "Din invändning i projektet ”{project}” har lösts."),
                    Map.entry("ACCOUNT_LOCKED", "Inloggningen låstes i {minutes} min efter fel lösenord. Om det inte var du, byt lösenord."),
                    Map.entry("UNKNOWN", "Ny avisering"),
                    Map.entry("INCOMSE", "inkomst"), Map.entry("EXPENSE", "utgift"),
                    Map.entry("TRANSFER", "överföring"), Map.entry("DEBT_PAYMENT", "skuldbetalning")));

    private NotificationTexts() {
    }

    // the user's language, Arabic when unknown (the first users are Arab)
    public static String languageOf(String language) {
        if (language == null) return "ar";
        String code = language.toLowerCase(Locale.ROOT);
        if (code.startsWith("en")) return "en";
        if (code.startsWith("sv")) return "sv";
        return "ar";
    }

    public static Text render(NotificationType type, Map<String, String> params, String language) {
        String lang = languageOf(language);
        Map<String, String> words = TEXTS.get(lang);
        Map<String, String> p = params == null ? Map.of() : params;
        String body = words.getOrDefault(type == null ? "UNKNOWN" : type.name(), words.get("UNKNOWN"))
                .replace("{name}", p.getOrDefault("name", ""))
                .replace("{project}", p.getOrDefault("project", ""))
                .replace("{money}", money(p, words))
                .replace("{minutes}", p.getOrDefault("minutes", ""))
                .replace("{date}", date(p.get("endsAt"), lang))
                .replace("{days}", days(p.get("days"), lang));
        return new Text("MyBudget", body.trim());
    }

    // "expense 500 USD"
    private static String money(Map<String, String> p, Map<String, String> words) {
        String kind = p.get("kind") == null ? "" : words.getOrDefault(p.get("kind"), "");
        String amount = p.get("amount") == null ? "" : (p.get("amount") + " " + p.getOrDefault("currency", "")).trim();
        return (kind + " " + amount).trim();
    }

    // "10 December" in the language
    static String date(String iso, String lang) {
        if (iso == null || iso.isBlank()) return "";
        try {
            Locale locale = switch (lang) {
                case "en" -> Locale.ENGLISH;
                case "sv" -> Locale.forLanguageTag("sv");
                default -> Locale.forLanguageTag("ar");
            };
            return LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("d MMMM", locale));
        } catch (Exception e) {
            return iso;
        }
    }

    // "3 days" / "يبقى يومان" ... with the plural of each language
    static String days(String value, String lang) {
        int n;
        try {
            n = Integer.parseInt(value);
        } catch (Exception e) {
            return value == null ? "" : value;
        }
        return switch (lang) {
            case "en" -> n == 1 ? "1 day" : n + " days";
            case "sv" -> n == 1 ? "1 dag" : n + " dagar";
            default -> n == 1 ? "يبقى يوم واحد"
                    : n == 2 ? "يبقى يومان"
                    : n >= 3 && n <= 10 ? "تبقى " + n + " أيام"
                    : "يبقى " + n + " يوماً";
        };
    }
}
