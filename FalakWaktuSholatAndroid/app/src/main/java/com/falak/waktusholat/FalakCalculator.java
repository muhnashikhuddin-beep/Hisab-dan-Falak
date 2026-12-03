package com.falak.waktusholat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class FalakCalculator {

    public static class WidgetData {
        public String clockText;
        public String dateText;
        public String nextPrayerTitle;
        public String nextPrayerTime;
        public String countdownText;
        public String agendaText;
    }

    private static final String[] NAMA_HARI = {"Ahad", "Senin", "Selasa", "Rabu", "Kamis", "Jum'at", "Sabtu"};
    private static final String[] NAMA_PASARAN = {"Legi", "Pahing", "Pon", "Wage", "Kliwon"};
    private static final String[] MONTHS_SHORT = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};
    private static final String[] NAMA_BULAN_HIJRI = {
            "Muharram", "Safar", "Rabi'ul Awwal", "Rabi'ul Akhir",
            "Jumadil Ula", "Jumadil Akhir", "Rajab", "Sya'ban",
            "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah"
    };

    private static double sinD(double d) { return Math.sin(Math.toRadians(d)); }
    private static double cosD(double d) { return Math.cos(Math.toRadians(d)); }
    private static double tanD(double d) { return Math.tan(Math.toRadians(d)); }
    private static double asinD(double x) { return Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, x)))); }
    private static double acosD(double x) { return Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, x)))); }
    private static double atanD(double x) { return Math.toDegrees(Math.atan(x)); }
    private static double fix360(double d) { d = d % 360.0; return d < 0 ? d + 360.0 : d; }

    private static double jdFromDate(int year, int month, int day, double hourFloat) {
        int y = year, m = month;
        if (m <= 2) { y -= 1; m += 12; }
        int a = y / 100;
        int b = 2 - a + (a / 4);
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + hourFloat / 24.0 + b - 1524.5;
    }

    private static String getPasaran(double jd) {
        long z = (long) Math.floor(jd + 0.5);
        int idx = (int) (((z % 5) + 5) % 5);
        return NAMA_PASARAN[idx];
    }

    private static int[] tabularGregorianToHijri(int y, int m, int d, int corrDays) {
        long jd = (long) Math.floor(jdFromDate(y, m, d, 12.0) + 0.5) + corrDays;
        long l = jd - 1948440 + 10632;
        long n = (l - 1) / 10631;
        l = l - 10631 * n + 354;
        long j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238);
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29;
        int hm = (int) ((24 * l) / 709);
        int hd = (int) (l - ((709 * hm) / 24));
        int hy = (int) (30 * n + j - 30);
        if (hm < 1) hm = 1;
        if (hm > 12) hm = 12;
        return new int[]{hy, hm, hd};
    }

    private static double[] computeEphemeris(int y, int m, int d, double tzOffset) {
        double jd = jdFromDate(y, m, d, 12.0 - tzOffset);
        double T = (jd - 2451545.0) / 36525.0;
        double L0 = fix360(280.46646 + 36000.76983 * T);
        double M = fix360(357.52911 + 35999.05029 * T);
        double C = (1.914602 - 0.004817 * T) * sinD(M) + (0.019993 - 0.000101 * T) * sinD(2 * M);
        double lam = fix360(L0 + C);
        double eps = 23.439291 - 0.0130042 * T;
        double decl = asinD(sinD(eps) * sinD(lam));
        double y2 = Math.pow(tanD(eps / 2.0), 2);
        double ecc = 0.016708634;
        double eMin = 4.0 * Math.toDegrees(
                y2 * sinD(2 * L0) - 2 * ecc * sinD(M)
                        + 4 * ecc * y2 * sinD(M) * cosD(2 * L0)
                        - 0.5 * y2 * y2 * sinD(4 * L0) - 1.25 * ecc * ecc * sinD(2 * M)
        );
        return new double[]{decl, eps, lam, eMin / 60.0};
    }

    private static double calcTimeForAngle(double hVal, double P, double D, int dir, double ikhMin) {
        double denom = cosD(P) * cosD(D);
        double cosT = denom != 0 ? (sinD(hVal) - sinD(P) * sinD(D)) / denom : 0;
        double clamped = Math.max(-1.0, Math.min(1.0, cosT));
        double tHours = acosD(clamped) / 15.0;
        double wisRaw = (dir == 0) ? 12.0 : (dir < 0 ? 12.0 - tHours : 12.0 + tHours);
        return wisRaw + (ikhMin / 60.0);
    }

    private static String fmtClock24(double hours) {
        long sec = Math.round(hours * 3600.0);
        sec = ((sec % 86400) + 86400) % 86400;
        long hh = sec / 3600;
        long mm = (sec % 3600) / 60;
        return String.format(Locale.US, "%02d:%02d", hh, mm);
    }

    private static String fmtWis12(double hours) {
        long sec = Math.round(hours * 3600.0);
        sec = ((sec % 86400) + 86400) % 86400;
        long hh = sec / 3600;
        long mm = (sec % 3600) / 60;
        if (hh >= 13) hh -= 12;
        if (hh == 0) hh = 12;
        return String.format(Locale.US, "%02d:%02d", hh, mm);
    }

    private static String fmtDiffHM(double diffHours) {
        long totalMin = Math.max(0, Math.round(diffHours * 60.0));
        long hh = totalMin / 60;
        long mm = totalMin % 60;
        return String.format(Locale.US, "-%02d:%02d", hh, mm);
    }

    public static WidgetData computeForNow(String stateJson) {
        JSONObject st = new JSONObject();
        try {
            if (stateJson != null && !stateJson.isEmpty()) st = new JSONObject(stateJson);
        } catch (Exception ignored) {}

        String timeSystem = st.optString("timeSystem", "wis");
        double lat = st.optDouble("lat", -6.7450);
        double lon = st.optDouble("lon", 111.6650);
        double elev = Math.max(0.0, st.optDouble("elev", 5.0));
        String tzPreset = st.optString("tzPreset", "WIB");
        String astroMode = st.optString("astroMode", "auto");
        double manualEps = st.optDouble("manualEps", 23.4378);
        double manualLam = st.optDouble("manualLam", 249.0);
        double manualD = st.optDouble("manualD", -21.7989);
        String eMode = st.optString("eMode", "auto");
        double manualE = st.optDouble("manualE", 0.1847);

        double hShubuh = st.optDouble("hShubuh", -20.0);
        double hIsya = st.optDouble("hIsya", -18.0);
        double hDhuha = st.optDouble("hDhuha", 4.5);
        double imsakOffset = st.optDouble("imsakOffset", -10.0);
        double ikhDef = st.optDouble("ikhtiyatMin", 2.0);
        boolean ikhActive = st.optBoolean("ikhtiyatActive", true);
        JSONObject ikhPer = st.optJSONObject("ikhtiyatPer");
        int hijriCorr = st.optInt("hijriCorr", 0);

        double bd = 105.0;
        double tzOffset = 7.0;
        String tzLabel = "WIB";
        if ("WITA".equals(tzPreset)) { bd = 120.0; tzOffset = 8.0; tzLabel = "WITA"; }
        else if ("WIT".equals(tzPreset)) { bd = 135.0; tzOffset = 9.0; tzLabel = "WIT"; }

        Calendar cal = Calendar.getInstance();
        int y = cal.get(Calendar.YEAR);
        int m = cal.get(Calendar.MONTH) + 1;
        int d = cal.get(Calendar.DAY_OF_MONTH);
        int dow = cal.get(Calendar.DAY_OF_WEEK) - 1; // 0 = Ahad

        double[] eph = computeEphemeris(y, m, d, tzOffset);
        double D = "manual_d".equals(astroMode) ? manualD
                : ("eps_lam".equals(astroMode) ? asinD(sinD(manualEps) * sinD(manualLam)) : eph[0]);
        double eHours = "manual".equals(eMode) ? manualE : eph[3];
        double tafawut = (bd - lon) / 15.0 - eHours;

        double dip = 0.0293 * Math.sqrt(elev);
        double hHorizon = -(0.8333 + dip);
        double hAshar = atanD(1.0 / (tanD(Math.abs(lat - D)) + 1.0));

        double ikhShubuh = !ikhActive ? 0.0 : (ikhPer != null ? ikhPer.optDouble("shubuh", ikhDef) : ikhDef);
        double ikhTerbit = !ikhActive ? 0.0 : (ikhPer != null ? ikhPer.optDouble("terbit", -ikhDef) : -ikhDef);
        double ikhDhuha = !ikhActive ? 0.0 : (ikhPer != null ? ikhPer.optDouble("dhuha", ikhDef) : ikhDef);
        double ikhDzuhur = !ikhActive ? 0.0 : (ikhPer != null ? ikhPer.optDouble("dzuhur", ikhDef) : ikhDef);
        double ikhAshar = !ikhActive ? 0.0 : (ikhPer != null ? ikhPer.optDouble("ashar", ikhDef) : ikhDef);
        double ikhMaghrib = !ikhActive ? 0.0 : (ikhPer != null ? ikhPer.optDouble("maghrib", ikhDef) : ikhDef);
        double ikhIsya = !ikhActive ? 0.0 : (ikhPer != null ? ikhPer.optDouble("isya", ikhDef) : ikhDef);

        double wisShubuh = calcTimeForAngle(hShubuh, lat, D, -1, ikhShubuh);
        double wisImsak = wisShubuh + imsakOffset / 60.0;
        double wisTerbit = calcTimeForAngle(hHorizon, lat, D, -1, ikhTerbit);
        double wisDhuha = calcTimeForAngle(hDhuha, lat, D, -1, ikhDhuha);
        double wisDzuhur = 12.0 + ikhDzuhur / 60.0;
        double wisAshar = calcTimeForAngle(hAshar, lat, D, 1, ikhAshar);
        double wisMaghrib = calcTimeForAngle(hHorizon, lat, D, 1, ikhMaghrib);
        double wisIsya = calcTimeForAngle(hIsya, lat, D, 1, ikhIsya);

        String[] names = {"Imsak", "Shubuh", "Terbit", "Dhuha", "Dzuhur", "Ashar", "Maghrib", "Isya'"};
        double[] wisTimes = {wisImsak, wisShubuh, wisTerbit, wisDhuha, wisDzuhur, wisAshar, wisMaghrib, wisIsya};

        double nowH = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 + cal.get(Calendar.SECOND) / 3600.0;
        boolean isWis = "wis".equals(timeSystem);

        WidgetData out = new WidgetData();
        out.clockText = isWis ? (fmtWis12(nowH - tafawut) + " WIS") : (fmtClock24(nowH) + " " + tzLabel);

        double jdNoon = jdFromDate(y, m, d, 12.0);
        int[] hijri = tabularGregorianToHijri(y, m, d, hijriCorr);
        out.dateText = NAMA_HARI[dow] + " " + getPasaran(jdNoon) + ", " + d + " " + MONTHS_SHORT[m - 1] + " " + y
                + " • " + hijri[2] + " " + NAMA_BULAN_HIJRI[hijri[1] - 1] + " " + hijri[0] + " H";

        int nextIdx = -1;
        for (int i = 0; i < names.length; i++) {
            if (wisTimes[i] + tafawut > nowH) {
                nextIdx = i;
                break;
            }
        }

        if (nextIdx >= 0) {
            double localT = wisTimes[nextIdx] + tafawut;
            out.nextPrayerTitle = "Menuju " + names[nextIdx];
            out.nextPrayerTime = "Masuk " + (isWis ? (fmtWis12(wisTimes[nextIdx]) + " WIS") : (fmtClock24(localT) + " " + tzLabel));
            out.countdownText = fmtDiffHM(localT - nowH);
        } else {
            Calendar tom = (Calendar) cal.clone();
            tom.add(Calendar.DAY_OF_MONTH, 1);
            double[] ephTom = computeEphemeris(tom.get(Calendar.YEAR), tom.get(Calendar.MONTH) + 1, tom.get(Calendar.DAY_OF_MONTH), tzOffset);
            double DTom = "manual_d".equals(astroMode) ? manualD
                    : ("eps_lam".equals(astroMode) ? asinD(sinD(manualEps) * sinD(manualLam)) : ephTom[0]);
            double eTom = "manual".equals(eMode) ? manualE : ephTom[3];
            double tafTom = (bd - lon) / 15.0 - eTom;
            double wisImsakTom = calcTimeForAngle(hShubuh, lat, DTom, -1, ikhShubuh) + imsakOffset / 60.0;
            double localImsakTom = wisImsakTom + tafTom;
            out.nextPrayerTitle = "Menuju Imsak (Besok)";
            out.nextPrayerTime = "Masuk " + (isWis ? (fmtWis12(wisImsakTom) + " WIS") : (fmtClock24(localImsakTom) + " " + tzLabel));
            out.countdownText = fmtDiffHM((24.0 - nowH) + localImsakTom);
        }

        // 4. Agenda Hari Ini
        String todayIso = String.format(Locale.US, "%04d-%02d-%02d", y, m, d);
        JSONArray agendas = st.optJSONArray("agendas");
        List<JSONObject> todayList = new ArrayList<>();
        if (agendas != null) {
            for (int i = 0; i < agendas.length(); i++) {
                JSONObject ag = agendas.optJSONObject(i);
                if (ag != null && todayIso.equals(ag.optString("date"))) {
                    todayList.add(ag);
                }
            }
        }
        if (todayList.isEmpty()) {
            out.agendaText = "Tidak ada agenda hari ini.";
        } else {
            Collections.sort(todayList, new Comparator<JSONObject>() {
                @Override
                public int compare(JSONObject a, JSONObject b) {
                    return a.optString("start", "").compareTo(b.optString("start", ""));
                }
            });
            StringBuilder sb = new StringBuilder();
            int showCount = Math.min(2, todayList.size());
            for (int i = 0; i < showCount; i++) {
                if (i > 0) sb.append("\n");
                JSONObject ag = todayList.get(i);
                sb.append("• ").append(ag.optString("start", "08:00"))
                        .append(" ").append(ag.optString("title", "Agenda"));
            }
            if (todayList.size() > 2) {
                sb.append(" (+").append(todayList.size() - 2).append(" lainnya)");
            }
            out.agendaText = sb.toString();
        }
        return out;
    }
}
