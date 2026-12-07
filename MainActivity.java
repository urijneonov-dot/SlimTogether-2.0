package com.slimtogether.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String PREFS = "slim_together_data";
    private SharedPreferences prefs;

    private LinearLayout content;
    private TextView weightValue, goalValue, waterValue, caloriesValue, activityValue;
    private TextView weightProgressText, waterProgressText, caloriesProgressText, activityProgressText;
    private ProgressBar weightProgress, waterProgress, caloriesProgress, activityProgress;

    private double weight, goal;
    private int water, calories, activity;
    private int waterGoal, calorieGoal, activityGoal;
    private String today;

    private final int green = Color.rgb(28, 112, 75);
    private final int dark = Color.rgb(18, 61, 43);
    private final int pale = Color.rgb(235, 246, 239);
    private final int gray = Color.rgb(95, 105, 99);

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        weight = Double.longBitsToDouble(prefs.getLong("weight",
                Double.doubleToLongBits(80.0)));
        goal = Double.longBitsToDouble(prefs.getLong("goal",
                Double.doubleToLongBits(70.0)));

        // Сохраняем исходный вес один раз, до любых изменений пользователем.
        if (!prefs.contains("start_weight")) {
            prefs.edit().putFloat("start_weight", (float) weight).apply();
        }

        waterGoal = prefs.getInt("water_goal", 2000);
        calorieGoal = prefs.getInt("calorie_goal", 2000);
        activityGoal = prefs.getInt("activity_goal", 30);

        String savedDay = prefs.getString("daily_date", "");
        if (!today.equals(savedDay)) {
            water = 0;
            calories = 0;
            activity = 0;
            prefs.edit()
                    .putString("daily_date", today)
                    .putInt("water", 0)
                    .putInt("calories", 0)
                    .putInt("activity", 0)
                    .apply();
        } else {
            water = prefs.getInt("water", 0);
            calories = prefs.getInt("calories", 0);
            activity = prefs.getInt("activity", 0);
        }

        buildScreen();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(pale);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(22), dp(18), dp(28));
        scroll.addView(content);

        TextView title = new TextView(this);
        title.setText("SlimTogether 2.0");
        title.setTextColor(dark);
        title.setTextSize(27);
        title.setTypeface(null, 1);
        content.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Маленькие шаги — большие перемены");
        subtitle.setTextColor(gray);
        subtitle.setTextSize(14);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
        subLp.bottomMargin = dp(18);
        content.addView(subtitle, subLp);

        addMetricCard("Текущий вес", "Изменить вес", v ->
                editNumber("Текущий вес (кг)", weight, 1, 500, n -> {
                    weight = n;
                    saveWeightHistory();
                    save();
                    refresh();
                }), "weight");
        addMetricCard("Целевой вес", "Изменить цель", v ->
                editNumber("Целевой вес (кг)", goal, 1, 500, n -> {
                    goal = n;
                    save();
                    refresh();
                }), "goal");

        addMetricCard("Вода", "+ 250 мл", v -> {
            water = Math.min(20000, water + 250);
            save();
            refresh();
        }, "water");
        addSmallAction("− 250 мл воды", () -> {
            water = Math.max(0, water - 250);
            save();
            refresh();
        });

        addMetricCard("Калории", "Добавить калории", v ->
                editInteger("Сколько калорий добавить?", calories, 0, 10000, n -> {
                    calories = Math.min(50000, calories + n);
                    save();
                    refresh();
                }), "calories");

        addMetricCard("Активность", "+ 10 минут", v -> {
            activity = Math.min(1440, activity + 10);
            save();
            refresh();
        }, "activity");
        addSmallAction("+ 30 минут активности", () -> {
            activity = Math.min(1440, activity + 30);
            save();
            refresh();
        });

        addSectionTitle("Дневные цели");
        addSettingsButton("Настроить нормы воды, калорий и активности", () ->
                editGoals());

        addSectionTitle("История и данные");
        addSettingsButton("История веса", () -> showWeightHistory());
        addSettingsButton("Сбросить показатели за сегодня", () ->
                new AlertDialog.Builder(this)
                        .setMessage("Сбросить воду, калории и активность за сегодня?")
                        .setNegativeButton("Отмена", null)
                        .setPositiveButton("Сбросить", (d, w) -> {
                            water = 0;
                            calories = 0;
                            activity = 0;
                            save();
                            refresh();
                        }).show());

        TextView note = new TextView(this);
        note.setText("Приложение помогает отслеживать привычки и не заменяет рекомендации врача.");
        note.setTextColor(gray);
        note.setTextSize(12);
        note.setPadding(dp(4), dp(16), dp(4), 0);
        content.addView(note);

        setContentView(scroll);
        refresh();
    }

    private void addMetricCard(String heading, String action,
                               View.OnClickListener listener, String type) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(13), dp(16), dp(12));
        card.setBackgroundColor(Color.WHITE);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(12);
        content.addView(card, lp);

        TextView h = new TextView(this);
        h.setText(heading);
        h.setTextColor(gray);
        h.setTextSize(14);
        card.addView(h);

        TextView value = new TextView(this);
        value.setTextColor(dark);
        value.setTextSize(24);
        value.setTypeface(null, 1);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(-1, -2);
        vlp.topMargin = dp(4);
        card.addView(value, vlp);

        ProgressBar bar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(8));
        blp.topMargin = dp(9);
        card.addView(bar, blp);

        TextView progressText = new TextView(this);
        progressText.setTextColor(gray);
        progressText.setTextSize(12);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = dp(4);
        card.addView(progressText, tlp);

        Button button = new Button(this);
        button.setText(action);
        button.setTextColor(green);
        button.setOnClickListener(listener);
        card.addView(button);

        if ("weight".equals(type)) {
            weightValue = value; weightProgress = bar; weightProgressText = progressText;
        } else if ("goal".equals(type)) {
            goalValue = value;
        } else if ("water".equals(type)) {
            waterValue = value; waterProgress = bar; waterProgressText = progressText;
        } else if ("calories".equals(type)) {
            caloriesValue = value; caloriesProgress = bar; caloriesProgressText = progressText;
        } else if ("activity".equals(type)) {
            activityValue = value; activityProgress = bar; activityProgressText = progressText;
        }
    }

    private void addSectionTitle(String text) {
        TextView title = new TextView(this);
        title.setText(text);
        title.setTextColor(dark);
        title.setTextSize(18);
        title.setTypeface(null, 1);
        title.setPadding(dp(2), dp(8), dp(2), dp(8));
        content.addView(title);
    }

    private void addSettingsButton(String text, Runnable action) {
        Button button = new Button(this);
        button.setText(text);
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(8);
        content.addView(button, lp);
    }

    private void addSmallAction(String text, Runnable action) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(green);
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(12);
        content.addView(button, lp);
    }

    private void refresh() {
        DecimalFormat df = new DecimalFormat("0.#");
        weightValue.setText(df.format(weight) + " кг");
        goalValue.setText(df.format(goal) + " кг");
        waterValue.setText(water + " / " + waterGoal + " мл");
        caloriesValue.setText(calories + " / " + calorieGoal + " ккал");
        activityValue.setText(activity + " / " + activityGoal + " мин");

        int weightPct = 0;
        if (weight > 0 && goal > 0) {
            double start = prefs.getFloat("start_weight", (float) weight);
            double total = Math.abs(start - goal);

            if (total < 0.0001) {
                weightPct = Math.abs(weight - goal) < 0.0001 ? 100 : 0;
            } else {
                // Учитываем направление цели: похудение или набор веса.
                double done = start > goal ? start - weight : weight - start;
                weightPct = (int) Math.max(0, Math.min(100, done / total * 100));
            }
        }
        weightProgress.setProgress(weightPct);
        weightProgressText.setText("Прогресс к цели: " + weightPct + "%");

        setProgress(waterProgress, waterProgressText, water, waterGoal, "дневной цели");
        setProgress(caloriesProgress, caloriesProgressText, calories, calorieGoal, "от дневной цели");
        setProgress(activityProgress, activityProgressText, activity, activityGoal, "дневной цели");
    }

    private void setProgress(ProgressBar bar, TextView text, int value,
                             int target, String suffix) {
        int pct = target <= 0 ? 0 : (int) Math.min(100, value * 100.0 / target);
        bar.setProgress(pct);
        text.setText(pct + "% " + suffix);
    }

    private interface NumberAction { void apply(double value); }
    private interface IntegerAction { void apply(int value); }

    private void editNumber(String label, double current, double min, double max,
                            NumberAction action) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL
                | InputType.TYPE_NUMBER_FLAG_SIGNED);
        input.setText(new DecimalFormat("0.#", java.text.DecimalFormatSymbols
                .getInstance(Locale.US)).format(current));
        new AlertDialog.Builder(this).setTitle(label).setView(input)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", (d, w) -> {
                    try {
                        double n = Double.parseDouble(input.getText().toString()
                                .trim().replace(',', '.'));
                        if (n >= min && n <= max) {
                            action.apply(n);
                        } else {
                            toast("Введи значение от " + min + " до " + max);
                        }
                    } catch (Exception e) {
                        toast("Проверь введённое число");
                    }
                }).show();
    }

    private void editInteger(String label, int current, int min, int max,
                             IntegerAction action) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("Например, 300");
        new AlertDialog.Builder(this).setTitle(label).setView(input)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Добавить", (d, w) -> {
                    try {
                        int n = Integer.parseInt(input.getText().toString().trim());
                        if (n >= min && n <= max) {
                            action.apply(n);
                        } else {
                            toast("Введи число от " + min + " до " + max);
                        }
                    } catch (Exception e) {
                        toast("Введи целое число");
                    }
                }).show();
    }

    private void editGoals() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(8), dp(20), 0);

        EditText waterInput = goalInput("Вода, мл в день", waterGoal);
        EditText calorieInput = goalInput("Калории, ккал в день", calorieGoal);
        EditText activityInput = goalInput("Активность, минут в день", activityGoal);
        layout.addView(waterInput);
        layout.addView(calorieInput);
        layout.addView(activityInput);

        new AlertDialog.Builder(this).setTitle("Дневные цели")
                .setView(layout)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", (d, w) -> {
                    try {
                        int wg = Integer.parseInt(waterInput.getText().toString().trim());
                        int cg = Integer.parseInt(calorieInput.getText().toString().trim());
                        int ag = Integer.parseInt(activityInput.getText().toString().trim());
                        if (wg < 250 || wg > 10000 || cg < 500 || cg > 10000
                                || ag < 1 || ag > 600) {
                            toast("Проверь диапазоны введённых целей");
                            return;
                        }
                        waterGoal = wg;
                        calorieGoal = cg;
                        activityGoal = ag;
                        save();
                        refresh();
                    } catch (Exception e) {
                        toast("Введи целые числа во все поля");
                    }
                }).show();
    }

    private EditText goalInput(String hint, int value) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint(hint);
        input.setText(String.valueOf(value));
        return input;
    }

    private void saveWeightHistory() {
        String key = "weight_history";
        String old = prefs.getString(key, "");
        String entry = today + " — " + new DecimalFormat("0.#").format(weight) + " кг";
        String[] lines = old.split("\\n");
        StringBuilder updated = new StringBuilder(entry);
        int kept = 0;
        for (String line : lines) {
            if (line.trim().length() > 0 && !line.startsWith(today)
                    && kept < 29) {
                updated.append("\n").append(line);
                kept++;
            }
        }
        prefs.edit()
                .putString(key, updated.toString())
                .apply();
    }

    private void showWeightHistory() {
        String history = prefs.getString("weight_history", "");
        if (history.trim().isEmpty()) {
            history = "История пока пуста.\nИзмени текущий вес, чтобы добавить первую запись.";
        }
        new AlertDialog.Builder(this)
                .setTitle("История веса")
                .setMessage(history)
                .setPositiveButton("Закрыть", null)
                .show();
    }

    private void save() {
        prefs.edit()
                .putLong("weight", Double.doubleToLongBits(weight))
                .putLong("goal", Double.doubleToLongBits(goal))
                .putInt("water", water)
                .putInt("calories", calories)
                .putInt("activity", activity)
                .putInt("water_goal", waterGoal)
                .putInt("calorie_goal", calorieGoal)
                .putInt("activity_goal", activityGoal)
                .putString("daily_date", today)
                .apply();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
