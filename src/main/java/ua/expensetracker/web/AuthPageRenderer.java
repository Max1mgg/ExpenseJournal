package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Формує сторінки входу й реєстрації у спільному оформленні застосунку. */
final class AuthPageRenderer {
    /** Забороняє створювати екземпляри класу зі статичними методами. */
    private AuthPageRenderer() { }

    /** Рендерить сторінку автентифікації без додаткового інформаційного повідомлення. */
    static void render(HttpServletResponse response, String context, boolean registration, String error)
            throws IOException {
        render(response, context, registration, error, null);
    }

    /** Рендерить форму входу або реєстрації з повідомленнями про помилку чи успіх. */
    static void render(HttpServletResponse response, String context, boolean registration, String error, String info)
            throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        String title = registration ? "Створити обліковий запис" : "Вітаємо знову";
        String intro = registration ? "Створи акаунт, щоб почати вести журнал витрат."
                : "Увійди, щоб переглянути свій журнал витрат.";
        String action = registration ? "/register" : "/login";
        StringBuilder content = new StringBuilder("<div class='auth-layout'><section class='panel auth-card' aria-labelledby='auth-title'>")
                .append("<div class='auth-brand'><span class='brand-mark' aria-hidden='true'>◈</span></div>")
                .append("<p class='eyebrow'>Журнал витрат</p><h1 id='auth-title'>").append(title).append("</h1><p class='auth-intro'>")
                .append(intro).append("</p>");
        if (error != null) content.append("<div class='form-error' role='alert'>").append(PageLayout.escape(error)).append("</div>");
        if (info != null) content.append("<div class='toast' role='status' aria-live='polite'>")
                .append(PageLayout.escape(info)).append("</div>");
        content.append("<form id='").append(registration ? "register-form" : "login-form").append("' method='post' action='")
                .append(PageLayout.escape(context)).append(action).append("'><div class='field'><label for='username'>Ім’я користувача</label>")
                .append("<input id='username' name='username' minlength='3' maxlength='30' ")
                .append(registration ? "pattern='[A-Za-z0-9_]+' " : "")
                .append("autocomplete='username' required autofocus>");
        if (registration) content.append("<span class='help-text'>3–30 символів: латинські літери, цифри або знак підкреслення.</span>");
        content.append("</div><div class='field'><label for='password'>Пароль</label><div class='input-with-action'>")
                .append("<input id='password' name='password' type='password' ")
                .append(registration ? "minlength='8' autocomplete='new-password' " : "autocomplete='current-password' ")
                .append("required><button class='button button-quiet show-password' type='button' data-toggle-password='password' aria-pressed='false'>Показати</button></div>");
        if (registration) content.append("<span class='help-text'>Щонайменше 8 символів.</span>");
        content.append("</div>");
        if (registration) content.append("<div class='field'><label for='password-repeat'>Повторіть пароль</label><div class='input-with-action'>")
                .append("<input id='password-repeat' name='passwordRepeat' type='password' minlength='8' autocomplete='new-password' required>")
                .append("<button class='button button-quiet show-password' type='button' data-toggle-password='password-repeat' aria-pressed='false'>Показати</button>")
                .append("</div><span class='help-text' id='password-repeat-help'>Введіть той самий пароль ще раз.</span></div>");
        content.append("<button class='button' type='submit'>").append(registration ? "Створити акаунт" : "Увійти")
                .append("</button></form><p class='auth-footer'>");
        if (registration) content.append("Вже маєш обліковий запис? <a href='").append(PageLayout.escape(context)).append("/login'>Увійти</a>");
        else content.append("Ще не маєш облікового запису? <a href='").append(PageLayout.escape(context)).append("/register'>Створити акаунт</a>");
        content.append("</p></section></div>");
        response.getWriter().write(PageLayout.render(context, title, "", null, null, content.toString(), false, false));
    }
}
