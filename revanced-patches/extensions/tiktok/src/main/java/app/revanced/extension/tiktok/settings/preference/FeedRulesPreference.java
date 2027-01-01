package app.revanced.extension.tiktok.settings.preference;

import static app.revanced.extension.tiktok.Utils.text;

import android.app.AlertDialog;
import android.content.Context;
import android.preference.Preference;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import app.revanced.extension.tiktok.Utils;
import app.revanced.extension.tiktok.feedfilter.FeedRules;
import app.revanced.extension.tiktok.settings.Settings;

@SuppressWarnings("deprecation")
public final class FeedRulesPreference extends Preference {
    public FeedRulesPreference(Context context) {
        super(context);
        setTitle(text(context, "Мои фильтры", "My filters"));
        refresh();
    }

    @Override
    protected void onBindView(View view) {
        super.onBindView(view);
        Utils.setTitleAndSummaryColor(view);
    }

    private void refresh() {
        Context c = getContext();
        FeedRules rules = FeedRules.read(Settings.FEED_RULES.get());
        setSummary(!rules.active(false)
                ? text(c, "Выключены. Слова, #теги, @авторы, длительность, возраст, просмотры и лайки.",
                        "Off. Words, #tags, @authors, duration, age, views and likes.")
                : rules.following
                    ? text(c, "Включены в рекомендациях и подписках", "On in For You and Following")
                    : text(c, "Включены только в рекомендациях", "On in For You only"));
    }

    private static void label(LinearLayout parent, String title) {
        TextView view = new TextView(parent.getContext());
        view.setText(title);
        view.setTextSize(14);
        parent.addView(view);
    }

    private static EditText number(LinearLayout parent, String hint, long current) {
        EditText field = new EditText(parent.getContext());
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setSingleLine(true);
        field.setHint(hint);
        field.setContentDescription(hint);
        if (current > 0) field.setText(Long.toString(current));
        parent.addView(field, new LinearLayout.LayoutParams(0, -2, 1));
        return field;
    }

    private static LinearLayout row(LinearLayout parent) {
        LinearLayout pair = new LinearLayout(parent.getContext());
        parent.addView(pair, -1, -2);
        return pair;
    }

    private static long read(EditText field) {
        String value = field.getText().toString().trim();
        return value.isEmpty() ? 0 : Long.parseLong(value);
    }

    private void save(String value) {
        Settings.FEED_RULES.save(value);
        refresh();
    }

    @Override
    protected void onClick() {
        Context c = getContext();
        FeedRules r = FeedRules.read(Settings.FEED_RULES.get());
        AlertDialog.Builder builder = new AlertDialog.Builder(c, android.R.style.Theme_Material_Dialog_Alert);
        Context theme = builder.getContext();
        ScrollView scroll = new ScrollView(theme);
        LinearLayout form = new LinearLayout(theme);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * c.getResources().getDisplayMetrics().density);
        form.setPadding(pad, pad / 2, pad, 0);
        scroll.addView(form);
        label(form, text(c, "Скрывать по фрагменту подписи, #тегу или точному @имени. Разделяйте запятыми или переносом строки.",
                "Hide posts by caption substring, #tag or exact @handle. Separate with commas or new lines."));
        EditText terms = new EditText(theme);
        terms.setFilters(new InputFilter[]{new InputFilter.LengthFilter(FeedRules.MAX_TEXT)});
        terms.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        terms.setHint(text(c, "розыгрыш, #спойлер, @имя", "giveaway, #spoiler, @handle"));
        terms.setText(r.terms);
        terms.setMinLines(2);
        terms.setMaxLines(5);
        form.addView(terms);
        label(form, text(c, "Максимум. Пустое поле или 0 снимает ограничение.",
                "Maximum. Leave blank or use 0 for no limit."));
        LinearLayout limits = row(form);
        EditText seconds = number(limits, text(c, "Длина, сек", "Length, sec"), r.seconds);
        EditText days = number(limits, text(c, "Возраст, дн.", "Age, days"), r.days);
        String from = text(c, "От", "Min"), to = text(c, "До", "Max");
        label(form, text(c, "Просмотры", "Views"));
        LinearLayout views = row(form);
        EditText minViews = number(views, from, r.minViews);
        EditText maxViews = number(views, to, r.maxViews);
        label(form, text(c, "Лайки", "Likes"));
        LinearLayout likes = row(form);
        EditText minLikes = number(likes, from, r.minLikes);
        EditText maxLikes = number(likes, to, r.maxLikes);
        CheckBox following = new CheckBox(theme);
        following.setText(text(c, "Применять и в подписках", "Also filter Following"));
        following.setChecked(r.following);
        form.addView(following);
        label(form, text(c, "Действует на новые загрузки ленты. Слишком строгие условия могут скрыть все ролики.",
                "Applies to newly loaded posts. Strict filters may hide every video."));
        AlertDialog dialog = builder.setTitle(getTitle()).setView(scroll)
                .setPositiveButton(text(c, "Сохранить", "Save"), null)
                .setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton(text(c, "Сброс", "Reset"), null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v ->
                new AlertDialog.Builder(theme).setMessage(text(c, "Удалить только мои фильтры ленты?",
                        "Clear only my custom feed filters?"))
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(android.R.string.ok, (d, i) -> {
                            save("");
                            dialog.dismiss();
                        }).show());
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            EditText[] fields = {seconds, days, minViews, maxViews, minLikes, maxLikes};
            long[] values = new long[fields.length];
            for (int i = 0; i < fields.length; ++i) {
                try {
                    values[i] = read(fields[i]);
                    if (values[i] < 0) throw new NumberFormatException();
                } catch (NumberFormatException invalid) {
                    fields[i].requestFocus();
                    fields[i].setError(text(c, "Некорректное число", "Invalid number"));
                    return;
                }
                if ((i == 3 || i == 5) && values[i] > 0 && values[i] < values[i - 1]) {
                    fields[i].requestFocus();
                    fields[i].setError(text(c, "Максимум меньше минимума", "Maximum is below minimum"));
                    return;
                }
            }
            save(new FeedRules(terms.getText().toString(), following.isChecked(),
                    values[0], values[1], values[2], values[3], values[4], values[5]).encode());
            dialog.dismiss();
        });
    }
}
