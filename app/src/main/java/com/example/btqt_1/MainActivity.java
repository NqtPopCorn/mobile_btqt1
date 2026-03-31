package com.example.btqt_1;

import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import com.example.btqt_1.model.MetalPriceApiModel;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;

public class MainActivity extends AppCompatActivity {

    private TextView tvCurrentPrice, tvResultVnd;
    private EditText edtGoldAmount;
    private Spinner spinnerType, spinnerUnit;

    // Tỷ giá gốc từ API (Vàng Thế Giới)
    private double baseGoldToVndRate = 0.0;

    // Các lựa chọn hiện tại
    //  private String selectedCurrency = "VND";
    private String selectedType = "Vàng 24K";
    private String selectedUnit = "Ounce";
    private DecimalFormat formatVnd = new DecimalFormat("#,###");
    private LineChart lineChart;
    private TreeMap<String, Map<String, Double>> historicalData = new TreeMap<>();
    private ArrayList<String> xAxisDates = new ArrayList<>();
    private final String API_KEY  = "91f5c2ff0862934e4c203e3b277c8f6f";
    private MetalPriceApiModel apiModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvCurrentPrice = findViewById(R.id.tvCurrentPrice);
        edtGoldAmount = findViewById(R.id.edtGoldAmount);
        tvResultVnd = findViewById(R.id.tvResultVnd);

        spinnerType = findViewById(R.id.spinnerType);
        spinnerUnit = findViewById(R.id.spinnerUnit);
        lineChart = findViewById(R.id.lineChart);

        apiModel = new MetalPriceApiModel();

        setupSpinners();
        setupChartUI();
        setupInputListener();

        fetchLatestGoldPrice();
        fetchHistoricalData();
    }

    private void setupInputListener() {
        edtGoldAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                onInputChange(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupSpinners() {
        String[] types = {"Vàng 24K", "Vàng 18K", "Vàng nhẫn", "PNJ", "SJC"};
        String[] units = {"Ounce", "Lượng (Cây)", "Gram"};

        spinnerType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, types));
        spinnerUnit.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, units));

        AdapterView.OnItemSelectedListener spinnerListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                onSelectionChange();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };

        spinnerType.setOnItemSelectedListener(spinnerListener);
        spinnerUnit.setOnItemSelectedListener(spinnerListener);
    }

    private void setupChartUI() {
        Description description = new Description();
        description.setText("Biến động 7 ngày");
        lineChart.setDescription(description);

        lineChart.setDrawGridBackground(false);
        lineChart.setTouchEnabled(true);
        lineChart.setDragEnabled(true);
        lineChart.setScaleEnabled(true);

        XAxis xAxis = lineChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);

        lineChart.getAxisRight().setEnabled(false);
    }

    private void onSelectionChange() {
        selectedType = spinnerType.getSelectedItem().toString();
        selectedUnit = spinnerUnit.getSelectedItem().toString();

        updateCurrentPriceUI();
        onInputChange(edtGoldAmount.getText().toString());
        updateChart();
    }

    private double getTypeMultiplier() {
        switch (selectedType) {
            case "Vàng 18K":
                return 0.75;
            case "Vàng nhẫn":
                return 1.01;
            case "PNJ":
                return 1.03;
            case "SJC":
                return 1.08;
            default:
                return 1.0; // Vàng 24K
        }
    }

    private void onInputChange(String amountStr) {
        if (amountStr.isEmpty() || baseGoldToVndRate == 0) {
            tvResultVnd.setText("0 VND");
            return;
        }

        try {
            double amountInput = Double.parseDouble(amountStr);
            double amountInOunces = amountInput * getUnitToOunceMultiplier();
            double resultVnd = amountInOunces * baseGoldToVndRate * getTypeMultiplier();

            tvResultVnd.setText(formatVnd.format(resultVnd) + " VND");
        } catch (NumberFormatException e) {
            tvResultVnd.setText("Lỗi định dạng");
        }
    }

    private void updateCurrentPriceUI() {
        if (baseGoldToVndRate == 0) return;

        double pricePerUnitVnd = baseGoldToVndRate
            * getUnitToOunceMultiplier()
            * getTypeMultiplier();

        tvCurrentPrice.setText(
            "Giá (" + selectedType + "): "
                    + formatVnd.format(pricePerUnitVnd)
                    + " VND/" + selectedUnit
        );
    }

    private void updateChart() {
        if (historicalData.isEmpty()) return;

        ArrayList<Entry> entries = new ArrayList<>();
        xAxisDates.clear();

        int index = 0;

        SimpleDateFormat sdfInput = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
        SimpleDateFormat sdfOutput = new SimpleDateFormat("dd/MM", Locale.CHINA);

        for (Map.Entry<String, Map<String, Double>> dayEntry : historicalData.entrySet()) {
            String dateStr = dayEntry.getKey();
            Map<String, Double> rates = dayEntry.getValue();

            try {
                Date date = sdfInput.parse(dateStr);
                xAxisDates.add(sdfOutput.format(date));
            } catch (Exception e) {
                xAxisDates.add(dateStr);
            }
            if (rates.containsKey("XAU")) {
                double xauRate = rates.get("XAU");
                double priceVnd = 1 / xauRate;
                double finalPrice = priceVnd * getUnitToOunceMultiplier() * getTypeMultiplier();

                entries.add(new Entry(index, (float) finalPrice));
                index++;
            }
        }

        XAxis xAxis = lineChart.getXAxis();
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int i = (int) value;
                return (i >= 0 && i < xAxisDates.size()) ? xAxisDates.get(i) : "";
            }
        });

        LineDataSet dataSet = new LineDataSet(entries, "Lịch sử giá " + selectedType + " (VND/" + selectedUnit + ")");
        dataSet.setColor(Color.parseColor("#6A529D"));
        dataSet.setCircleColor(Color.parseColor("#FFB300"));
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawValues(false);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        lineChart.setData(new LineData(dataSet));
        lineChart.getDescription().setText("Giá 7 ngày qua (" + selectedType + ")");
        lineChart.animateX(800);
        lineChart.invalidate();
    }
    private void fetchHistoricalData() {
        SimpleDateFormat sdfApi = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Calendar calendar = Calendar.getInstance();

        String endDate = sdfApi.format(calendar.getTime());
        calendar.add(Calendar.DAY_OF_YEAR, -6);
        String startDate = sdfApi.format(calendar.getTime());

        apiModel.fetchHistorical(API_KEY, startDate, endDate,
            new MetalPriceApiModel.HistoricalCallback() {
                @Override
                public void onSuccess(Map<String, Map<String, Double>> data) {
                    historicalData.clear();
                    historicalData.putAll(data);
                    updateChart();
                }

                @Override
                public void onError(Throwable t) {
                    Toast.makeText(MainActivity.this,
                            "Lỗi tải dữ liệu biểu đồ",
                            Toast.LENGTH_SHORT).show();
                }
            });
    }

    private void fetchLatestGoldPrice() {
        apiModel.fetchLatestGoldPrice(API_KEY, new MetalPriceApiModel.LatestPriceCallback() {
            @Override
            public void onSuccess(double goldToVnd) {
                baseGoldToVndRate = goldToVnd;

                updateCurrentPriceUI();
                onInputChange(edtGoldAmount.getText().toString());
            }

            @Override
            public void onError(Throwable t) {
                Toast.makeText(MainActivity.this, "Lỗi mạng!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private double getUnitToOunceMultiplier() {
        // gia tri it thay doi -> khong can fetch
        switch (selectedUnit) {
            case "Lượng (Cây)": return 1.20565; // 1 Lượng = 1.20565 Ounce
            case "Gram": return 1.0 / 31.1035;  // 1 Ounce = 31.1035 Gram
            default: return 1.0; // Ounce
        }
    }
}