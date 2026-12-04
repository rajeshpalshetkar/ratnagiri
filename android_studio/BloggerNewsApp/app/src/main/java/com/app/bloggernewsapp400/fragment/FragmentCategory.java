package com.app.bloggernewsapp400.fragment;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.app.bloggernewsapp400.R;
import com.app.bloggernewsapp400.activity.ActivityPageDetail;
import com.app.bloggernewsapp400.database.prefs.SharedPref;
import com.app.bloggernewsapp400.model.Post;
import com.app.bloggernewsapp400.model.DistrictSection;
import com.app.bloggernewsapp400.model.DistrictSections;
import com.app.bloggernewsapp400.callback.CallbackConfig;
import com.google.gson.Gson;
import com.app.bloggernewsapp400.callback.CallbackPage;
import com.app.bloggernewsapp400.rest.RestAdapter;
import com.app.bloggernewsapp400.util.Tools;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Native Ratnagiri district information dashboard. Blogger is used only as the content API. */
public class FragmentCategory extends Fragment {
    private Activity activity;
    private SharedPref sharedPref;
    private RecyclerView recyclerView;
    private SwipeRefreshLayout swipe;
    private final Map<String, Post> pageBySlug = new LinkedHashMap<>();
    private final List<PageTile> tiles = new ArrayList<>();
    private boolean pagesLoaded = false;
    private boolean loadingPages = false;
    private PageTile pendingTile = null;

    private static class PageTile {
        final String title, description, slug, icon;
        PageTile(String title, String description, String slug, String icon) {
            this.title = title; this.description = description; this.slug = slug; this.icon = icon;
        }
    }

    @Override public void onAttach(@NonNull Context context) { super.onAttach(context); activity = (Activity) context; }

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        View root = inflater.inflate(R.layout.fragment_category, container, false);
        sharedPref = new SharedPref(activity);
        recyclerView = root.findViewById(R.id.recycler_view);
        swipe = root.findViewById(R.id.swipe_refresh_layout);
        swipe.setColorSchemeResources(R.color.color_light_primary);
        recyclerView.setLayoutManager(new GridLayoutManager(activity, 2));
        buildTiles();
        recyclerView.setAdapter(new RecyclerView.Adapter<TileHolder>() {
            @NonNull @Override public TileHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
                // UI only: modern card (icon badge + title + description), navy/gold accent.
                CardView card = new CardView(activity);
                card.setRadius(dp(16)); card.setCardElevation(dp(1));
                card.setUseCompatPadding(true);
                card.setCardBackgroundColor(Color.WHITE);

                LinearLayout box = new LinearLayout(activity);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(dp(12), dp(12), dp(12), dp(10));
                GradientDrawable border = new GradientDrawable();
                border.setColor(Color.WHITE);
                border.setCornerRadius(dp(16));
                border.setStroke(dp(1), Color.parseColor("#E6E9F0"));
                box.setBackground(border);

                LinearLayout header = new LinearLayout(activity);
                header.setOrientation(LinearLayout.HORIZONTAL);
                header.setGravity(Gravity.CENTER_VERTICAL);

                TextView icon = new TextView(activity);
                icon.setGravity(Gravity.CENTER);
                icon.setTextSize(18);
                GradientDrawable badge = new GradientDrawable();
                badge.setShape(GradientDrawable.OVAL);
                badge.setColor(Color.parseColor("#FBF3DF"));
                badge.setStroke(dp(1), Color.parseColor("#EAD9A8"));
                icon.setBackground(badge);
                header.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));

                TextView title = new TextView(activity);
                title.setTextColor(Color.parseColor("#1B2A4A"));
                title.setTextSize(14);
                title.setTypeface(null, Typeface.BOLD);
                title.setMaxLines(2);
                title.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                titleLp.setMarginStart(dp(8));
                header.addView(title, titleLp);

                box.addView(header, new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));

                TextView description = new TextView(activity);
                description.setTextColor(Color.parseColor("#5B6678"));
                description.setTextSize(12);
                description.setLineSpacing(dp(2), 1f);
                description.setMaxLines(3);
                description.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
                descLp.topMargin = dp(8);
                box.addView(description, descLp);

                card.addView(box, new CardView.LayoutParams(-1, dp(132)));

                if (Build.VERSION.SDK_INT >= 23) {
                    TypedValue tv = new TypedValue();
                    if (activity.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true) && tv.resourceId != 0) {
                        card.setForeground(activity.getDrawable(tv.resourceId));
                    }
                }
                return new TileHolder(card, icon, title, description);
            }
            @Override public void onBindViewHolder(@NonNull TileHolder holder, int position) {
                PageTile tile = tiles.get(position);
                holder.icon.setText(tile.icon);
                holder.title.setText(tile.title);
                holder.description.setText(tile.description);
                holder.description.setVisibility(tile.description == null || tile.description.isEmpty() ? View.GONE : View.VISIBLE);
                holder.itemView.setOnClickListener(v -> openTile(tile));
            }
            @Override public int getItemCount() { return tiles.size(); }
        });
        swipe.setOnRefreshListener(this::loadPages);
        loadPages();
        return root;
    }

    private void buildTiles() {
        tiles.clear();
        try {
            String json = sharedPref.getLastKnownConfig();
            if (json != null && !json.trim().isEmpty()) {
                CallbackConfig config = new Gson().fromJson(json, CallbackConfig.class);
                DistrictSections remote = config == null ? null : config.district_sections;
                if (remote != null && remote.enabled) {
                    if (remote.items != null) {
                        List<DistrictSection> configured = new ArrayList<>();
                        for (DistrictSection item : remote.items) {
                            if (item != null && item.enabled && item.slug != null && !item.slug.trim().isEmpty()) configured.add(item);
                        }
                        Collections.sort(configured, Comparator.comparingInt(item -> item.order));
                        for (DistrictSection item : configured) {
                            tiles.add(new PageTile(item.title == null ? "माहिती" : item.title, item.description == null ? "" : item.description, item.slug, item.icon == null ? "📌" : item.icon));
                        }
                    }
                    return;
                }
            }
        } catch (Exception e) {
            Log.e("FragmentCategory", "Remote district section config error", e);
        }
        tiles.add(new PageTile("जिल्हा परिचय", "रत्नागिरी जिल्ह्याची मूलभूत माहिती", "ratnagiri-district-information", "🏛️"));
        tiles.add(new PageTile("तालुके", "जिल्ह्यातील तालुके आणि त्यांची माहिती", "ratnagiri-district-talukas", "📍"));
        tiles.add(new PageTile("गाव निर्देशिका", "गावे आणि स्थानिक संदर्भ", "ratnagiri-village-directory", "🏘️"));
        tiles.add(new PageTile("पर्यटन स्थळे", "समुद्रकिनारे, किल्ले आणि निसर्गस्थळे", "ratnagiri-tourist-places", "🏝️"));
        tiles.add(new PageTile("शासकीय कार्यालये", "नागरिक सेवा आणि कार्यालयीन माहिती", "ratnagiri-government-offices-citizen-services", "🏢"));
        tiles.add(new PageTile("शिक्षण व आरोग्य", "शैक्षणिक आणि आरोग्य सुविधा", "ratnagiri-education-health-facilities", "🏥"));
        tiles.add(new PageTile("शेती व मत्स्यव्यवसाय", "शेती, मासेमारी आणि उद्योग", "ratnagiri-agriculture-fisheries-industries", "🌾"));
        tiles.add(new PageTile("वाहतूक", "रेल्वे, बस आणि महामार्ग", "ratnagiri-transport-railway-bus-highway", "🚌"));
        tiles.add(new PageTile("संस्कृती व खाद्यसंस्कृती", "सण, खाद्यपदार्थ आणि लोककला", "ratnagiri-culture-festivals-food-folk-art", "🎭"));
        tiles.add(new PageTile("इतिहास व किल्ले", "ऐतिहासिक वारसा आणि व्यक्तिमत्त्वे", "ratnagiri-history-forts-great-personalities", "🏰"));
        tiles.add(new PageTile("शासकीय योजना", "योजना, अनुदाने आणि लाभ", "ratnagiri-government-schemes-subsidies", "📋"));
        tiles.add(new PageTile("नोकरी व रोजगार", "नोकरी, रोजगार आणि करिअर", "ratnagiri-jobs-employment-career", "💼"));
        tiles.add(new PageTile("बँक व पोस्ट", "आर्थिक आणि टपाल सेवा", "ratnagiri-banks-post-office-financial-services", "🏦"));
        tiles.add(new PageTile("आपत्कालीन संपर्क", "पोलीस, अग्निशमन आणि रुग्णालये", "ratnagiri-emergency-contacts-police-fire-hospital", "🚨"));
        tiles.add(new PageTile("स्थानिक स्वराज्य संस्था", "ग्रामपंचायत आणि नगरपरिषद", "ratnagiri-gram-panchayat-municipal-councils", "🏛️"));
        tiles.add(new PageTile("जमीन अभिलेख", "७/१२, फेरफार आणि मालमत्ता", "ratnagiri-land-records-7-12-ferfar-property", "📑"));
        tiles.add(new PageTile("घरकुल व बांधकाम", "घरकुल योजना, परवानग्या आणि कर", "ratnagiri-housing-schemes-building-permission-property-tax", "🏠"));
        tiles.add(new PageTile("हवामान व आपत्ती", "पाऊस, हवामान आणि आपत्ती व्यवस्थापन", "ratnagiri-weather-rainfall-disaster-management", "🌦️"));
        tiles.add(new PageTile("पर्यावरण", "जैवविविधता आणि वन्यजीव", "ratnagiri-environment-biodiversity-wildlife", "🌿"));
        tiles.add(new PageTile("उद्योग व व्यवसाय", "MIDC आणि व्यवसाय संधी", "ratnagiri-industries-midc-business-opportunities", "🏭"));
        tiles.add(new PageTile("पर्यटन व्यवसाय", "होमस्टे आणि कृषी पर्यटन", "ratnagiri-tourism-business-homestay-agritourism", "🛏️"));
        tiles.add(new PageTile("महिला बचत गट", "स्वयं-सहायता गट आणि व्यवसाय", "ratnagiri-women-self-help-groups-business", "👩‍👩‍👧"));
        tiles.add(new PageTile("युवा व कौशल्य", "विद्यार्थी, करिअर आणि कौशल्य विकास", "ratnagiri-youth-student-career-skill-development", "🎓"));
        tiles.add(new PageTile("आरोग्य सेवा", "आरोग्य सुविधा आणि सरकारी योजना", "ratnagiri-health-services-government-health-schemes", "🩺"));
        tiles.add(new PageTile("पोलीस व नागरिक हक्क", "पोलीस ठाणे आणि ऑनलाइन तक्रारी", "ratnagiri-police-stations-citizen-rights-online-complaints", "👮"));
        tiles.add(new PageTile("न्यायालय व कायदेशीर मदत", "न्यायालये, लोकअदालत आणि विधी सेवा", "ratnagiri-courts-legal-aid-lok-adalat", "⚖️"));
        tiles.add(new PageTile("ग्रामविकास", "पाणी, रस्ते आणि स्वच्छता", "ratnagiri-village-development-water-roads-sanitation", "🚰"));
    }

    private void loadPages() {
        if (loadingPages || pagesLoaded) {
            swipe.setRefreshing(false);
            return;
        }
        if (!Tools.isConnect(activity)) {
            swipe.setRefreshing(false);
            showPendingLoadError();
            return;
        }
        try {
            String bloggerId = sharedPref.getBloggerId();
            String configuredKeys = sharedPref.getAPIKey();
            if (bloggerId == null || bloggerId.trim().isEmpty() || configuredKeys == null || configuredKeys.trim().isEmpty()) {
                swipe.setRefreshing(false);
                showPendingLoadError();
                return;
            }
            List<String> keys = Arrays.asList(configuredKeys.replace(", ", ",").split(","));
            String apiKey = keys.get(0).trim();
            if (apiKey.isEmpty()) {
                swipe.setRefreshing(false);
                showPendingLoadError();
                return;
            }
            loadingPages = true;
            RestAdapter.createApiPosts(bloggerId).getPages(apiKey, 100, null).enqueue(new Callback<CallbackPage>() {
                @Override public void onResponse(@NonNull Call<CallbackPage> call, @NonNull Response<CallbackPage> response) {
                    loadingPages = false;
                    CallbackPage body = response.isSuccessful() ? response.body() : null;
                    if (!response.isSuccessful()) {
                        String errorDetails = "";
                        try {
                            if (response.errorBody() != null) errorDetails = response.errorBody().string();
                        } catch (Exception ignored) { }
                        Log.e("RatnagiriPages", "Blogger Pages API HTTP " + response.code() + ": " + errorDetails);
                    }
                    if (body != null && body.items != null) {
                        Log.d("RatnagiriPages", "Blogger Pages API returned " + body.items.size() + " pages");
                        pageBySlug.clear();
                        for (Post page : body.items) {
                            String slug = slugOf(page.url);
                            if (slug != null && page.id != null) pageBySlug.put(slug, page);
                        }
                        pagesLoaded = true;
                    }
                    swipe.setRefreshing(false);
                    if (pendingTile != null) {
                        PageTile requested = pendingTile;
                        pendingTile = null;
                        if (pagesLoaded) openTile(requested);
                        else showPendingLoadError();
                    }
                }
                @Override public void onFailure(@NonNull Call<CallbackPage> call, @NonNull Throwable t) {
                    Log.e("RatnagiriPages", "Blogger Pages API request failed", t);
                    loadingPages = false;
                    swipe.setRefreshing(false);
                    showPendingLoadError();
                }
            });
        } catch (Exception e) {
            loadingPages = false;
            swipe.setRefreshing(false);
            showPendingLoadError();
        }
    }

    private void showPendingLoadError() {
        if (pendingTile != null && isAdded()) {
            Toast.makeText(activity, "माहिती सध्या मिळत नाही. कृपया थोड्या वेळाने पुन्हा प्रयत्न करा.", Toast.LENGTH_SHORT).show();
        }
    }

    private String slugOf(String url) {
        try { String path = Uri.parse(url).getLastPathSegment(); return path == null ? null : path.replace(".html", ""); }
        catch (Exception e) { return null; }
    }

    private void openTile(PageTile tile) {
        if (!pagesLoaded) {
            pendingTile = tile;
            Toast.makeText(activity, "माहिती लोड होत आहे. कृपया थोडा वेळ थांबा.", Toast.LENGTH_SHORT).show();
            loadPages();
            return;
        }
        Post page = pageBySlug.get(tile.slug);
        if (page == null || page.id == null) {
            Toast.makeText(activity, "हे माहिती पान सध्या उपलब्ध नाही.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(activity, ActivityPageDetail.class);
        intent.putExtra("id", page.id);
        intent.putExtra("title", page.title == null ? tile.title : page.title);
        startActivity(intent);
    }

    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }
    private static class TileHolder extends RecyclerView.ViewHolder {
        final TextView icon, title, description;
        TileHolder(@NonNull View itemView, TextView icon, TextView title, TextView description) {
            super(itemView); this.icon = icon; this.title = title; this.description = description;
        }
    }
}