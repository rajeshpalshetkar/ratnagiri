package com.app.bloggernewsapp400.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.OnBackPressedDispatcher;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.app.bloggernewsapp400.Config;
import com.app.bloggernewsapp400.R;
import com.app.bloggernewsapp400.callback.CallbackPageDetail;
import com.app.bloggernewsapp400.database.prefs.AdsPref;
import com.app.bloggernewsapp400.database.prefs.SharedPref;
import com.app.bloggernewsapp400.database.sqlite.DbFavorite;
import com.app.bloggernewsapp400.rest.RestAdapter;
import com.app.bloggernewsapp400.util.AdsManager;
import com.app.bloggernewsapp400.util.AppBarLayoutBehavior;
import com.app.bloggernewsapp400.util.Constant;
import com.app.bloggernewsapp400.util.Tools;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import androidx.core.content.ContextCompat;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.Arrays;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ActivityPageDetail extends AppCompatActivity {

    private Call<CallbackPageDetail> callbackCall = null;
    private View lytMainContent;
    ImageView primaryImage;
    private WebView webView;
    LinearLayout customView;
    FrameLayout fullScreenView;
    CoordinatorLayout parentView;
    private ShimmerFrameLayout lytShimmer;
    private SwipeRefreshLayout swipeRefreshLayout;
    String htmlText;
    private String singleChoiceSelected;
    DbFavorite dbFavorite;
    SharedPref sharedPref;
    AdsPref adsPref;
    AdsManager adsManager;
    BottomNavigationView navigation;
    String id, title;
    OnBackPressedDispatcher onBackPressedDispatcher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Tools.getTheme(this);
        setContentView(R.layout.activity_page_detail);

        id = getIntent().getStringExtra("id");
        title = getIntent().getStringExtra("title");

        dbFavorite = new DbFavorite(this);
        sharedPref = new SharedPref(this);
        adsPref = new AdsPref(this);
        adsManager = new AdsManager(this);
        Tools.setNavigation(this);
        setupFooterNavigation();
        adsManager.loadBannerAd(adsPref.getIsBannerHome());
        Tools.setupAppBarLayout(this);

        AppBarLayout appBarLayout = findViewById(R.id.appBarLayout);
        ((CoordinatorLayout.LayoutParams) appBarLayout.getLayoutParams()).setBehavior(new AppBarLayoutBehavior());

        swipeRefreshLayout = findViewById(R.id.swipe_refresh_layout);
        swipeRefreshLayout.setColorSchemeResources(R.color.color_light_primary);
        swipeRefreshLayout.setRefreshing(false);

        lytMainContent = findViewById(R.id.lyt_main_content);
        lytShimmer = findViewById(R.id.shimmer_view_container);
        parentView = findViewById(R.id.coordinatorLayout);

        webView = findViewById(R.id.content);
        customView = findViewById(R.id.custom_view);
        fullScreenView = findViewById(R.id.full_screen_view);
        primaryImage = findViewById(R.id.primary_image);

        requestAction();

        swipeRefreshLayout.setOnRefreshListener(() -> {
            lytShimmer.setVisibility(View.VISIBLE);
            lytShimmer.startShimmer();
            lytMainContent.setVisibility(View.GONE);
            requestAction();
        });

        setupToolbar();

        LinearLayout lytImage = findViewById(R.id.lyt_image);
        if (Config.ENABLE_NEW_APP_DESIGN) {
            lytImage.setPadding(
                    getResources().getDimensionPixelSize(R.dimen.item_post_padding_medium),
                    getResources().getDimensionPixelSize(R.dimen.item_post_padding_medium),
                    getResources().getDimensionPixelSize(R.dimen.item_post_padding_medium),
                    getResources().getDimensionPixelSize(R.dimen.gnt_no_margin)
            );
            CardView cardView = findViewById(R.id.card_view);
            cardView.setRadius(getResources().getDimensionPixelSize(R.dimen.corner_radius));
        } else {
            lytImage.setPadding(
                    getResources().getDimensionPixelSize(R.dimen.gnt_no_margin),
                    getResources().getDimensionPixelSize(R.dimen.gnt_no_margin),
                    getResources().getDimensionPixelSize(R.dimen.gnt_no_margin),
                    getResources().getDimensionPixelSize(R.dimen.gnt_no_margin)
            );
        }

        handleOnBackPressed();

    }


    private void setupFooterNavigation() {
        navigation = findViewById(R.id.navigation);
        navigation.getMenu().clear();
        if (sharedPref.getIsShowPageMenu()) {
            navigation.inflateMenu(R.menu.navigation_default);
        } else {
            navigation.inflateMenu(R.menu.navigation_no_page);
        }
        navigation.setLabelVisibilityMode(BottomNavigationView.LABEL_VISIBILITY_LABELED);
        // District information/Blogger page detail belongs to the Information tab.
        if (sharedPref.getIsShowPageMenu()) {
            navigation.setSelectedItemId(R.id.navigation_page);
        } else {
            // With the Page tab disabled, the district information screen is opened from Home.
            navigation.setSelectedItemId(R.id.navigation_recent);
        }
        if (sharedPref.getIsDarkTheme()) {
            navigation.setBackgroundColor(ContextCompat.getColor(this, R.color.color_dark_bottom_navigation));
        } else {
            navigation.setBackgroundColor(ContextCompat.getColor(this, R.color.color_light_bottom_navigation));
        }
        navigation.setOnItemSelectedListener(item -> {
            int tabIndex;
            if (item.getItemId() == R.id.navigation_recent) {
                tabIndex = 0;
            } else if (item.getItemId() == R.id.navigation_page) {
                tabIndex = 1;
            } else if (item.getItemId() == R.id.navigation_category) {
                tabIndex = sharedPref.getIsShowPageMenu() ? 2 : 1;
            } else if (item.getItemId() == R.id.navigation_favorite) {
                tabIndex = sharedPref.getIsShowPageMenu() ? 3 : 2;
            } else {
                return false;
            }
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("open_navigation_tab", tabIndex);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
            return true;
        });
    }

    public void handleOnBackPressed() {
        onBackPressedDispatcher = getOnBackPressedDispatcher();
        onBackPressedDispatcher.addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
            }
        });
    }

    private void requestAction() {
        showFailedView(false, "");
        swipeProgress(true);
        new Handler(Looper.getMainLooper()).postDelayed(this::requestPostAPI, Constant.DELAY_REFRESH);
    }

    private void requestPostAPI() {
        List<String> apiKeys = Arrays.asList(sharedPref.getAPIKey().replace(", ", ",").split(","));
        int totalKeys = (apiKeys.size() - 1);
        String apiKey;
        if (sharedPref.getApiKeyPosition() > totalKeys) {
            apiKey = apiKeys.get(0);
            sharedPref.updateApiKeyPosition(0);
        } else {
            apiKey = apiKeys.get(sharedPref.getApiKeyPosition());
        }
        this.callbackCall = RestAdapter.createApiPostDetail(sharedPref.getBloggerId(), "pages", id).getPageDetail(apiKey);
        this.callbackCall.enqueue(new Callback<>() {
            public void onResponse(@NonNull Call<CallbackPageDetail> call, @NonNull Response<CallbackPageDetail> response) {
                CallbackPageDetail resp = response.body();
                if (resp != null) {
                    displayData(resp);
                    swipeProgress(false);
                    lytMainContent.setVisibility(View.VISIBLE);
                    sharedPref.updateRetryToken(0);
                } else {
                    if (sharedPref.getRetryToken() < Constant.MAX_RETRY_TOKEN) {
                        if (sharedPref.getApiKeyPosition() >= totalKeys) {
                            sharedPref.updateApiKeyPosition(0);
                        } else {
                            sharedPref.updateApiKeyPosition(sharedPref.getApiKeyPosition() + 1);
                        }
                        new Handler().postDelayed(() -> requestPostAPI(), 100);
                        sharedPref.updateRetryToken(sharedPref.getRetryToken() + 1);
                    } else {
                        onFailRequest();
                        sharedPref.updateRetryToken(0);
                    }
                }
            }

            public void onFailure(@NonNull Call<CallbackPageDetail> call, @NonNull Throwable th) {
                Log.e("onFailure", "onFailure" + th.getMessage());
                if (!call.isCanceled()) {
                    onFailRequest();
                }
            }
        });
    }

    private void onFailRequest() {
        swipeProgress(false);
        lytMainContent.setVisibility(View.GONE);
        if (Tools.isConnect(this)) {
            showFailedView(true, getString(R.string.failed_text));
        } else {
            showFailedView(true, getString(R.string.failed_text));
        }
    }

    private void showFailedView(boolean show, String message) {
        View lytFailed = findViewById(R.id.lyt_failed_home);
        ((TextView) findViewById(R.id.failed_message)).setText(message);
        if (show) {
            lytFailed.setVisibility(View.VISIBLE);
        } else {
            lytFailed.setVisibility(View.GONE);
        }
        findViewById(R.id.failed_retry).setOnClickListener(view -> requestAction());
    }

    private void swipeProgress(final boolean show) {
        if (!show) {
            swipeRefreshLayout.setRefreshing(show);
            lytShimmer.setVisibility(View.GONE);
            lytShimmer.stopShimmer();
            lytMainContent.setVisibility(View.VISIBLE);
            return;
        }
        swipeRefreshLayout.post(() -> {
            swipeRefreshLayout.setRefreshing(show);
            lytShimmer.setVisibility(View.VISIBLE);
            lytShimmer.startShimmer();
            lytMainContent.setVisibility(View.GONE);
        });
    }

    private void displayData(CallbackPageDetail resp) {

        Document htmlData = Jsoup.parse(resp.content);
        Elements elements = htmlData.select("img[src]");
        LinearLayout imageLayout = findViewById(R.id.lyt_image);
        String firstImageUrl = elements.isEmpty() ? "" : elements.first().attr("src").trim();
        if (!firstImageUrl.isEmpty()) {
            imageLayout.setVisibility(View.VISIBLE);
            Glide.with(this)
                    .load(firstImageUrl.replace(" ", "%20"))
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .placeholder(R.drawable.bg_button_transparent)
                    .centerCrop()
                    .into(primaryImage);
            primaryImage.setVisibility(View.VISIBLE);
        } else {
            primaryImage.setVisibility(View.GONE);
            imageLayout.setVisibility(View.GONE);
        }

        if (htmlData.select("img").first() != null) {
            Element element = htmlData.select("img").first();
            assert element != null;
            if (element.hasAttr("src")) {
                element.remove();
            }
            htmlText = htmlData.toString();
        } else {
            htmlText = htmlData.toString();
        }

        Tools.displayPostDescription(this, webView, htmlData.toString(), customView, fullScreenView, sharedPref);

    }


    public void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        Tools.setupToolbar(this, toolbar, title, true);
    }

    @Override
    public boolean onCreateOptionsMenu(final Menu menu) {
        getMenuInflater().inflate(R.menu.menu_page_detail, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        if (menuItem.getItemId() == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed();
        } else if (menuItem.getItemId() == R.id.action_font_size) {
            String[] items = getResources().getStringArray(R.array.dialog_font_size);
            singleChoiceSelected = items[sharedPref.getFontSize()];
            int itemSelected = sharedPref.getFontSize();
            new MaterialAlertDialogBuilder(ActivityPageDetail.this)
                    .setTitle(getString(R.string.title_dialog_font_size))
                    .setSingleChoiceItems(items, itemSelected, (dialogInterface, i) -> singleChoiceSelected = items[i])
                    .setPositiveButton(R.string.dialog_option_ok, (dialogInterface, i) -> {
                        int selectedIndex = Arrays.asList(items).indexOf(singleChoiceSelected);
                        sharedPref.updateFontSize(selectedIndex >= 0 ? selectedIndex : 2);
                        Tools.applyWebViewTextSize(webView, sharedPref);
                        dialogInterface.dismiss();
                    })
                    .show();
        } else {
            return super.onOptionsItemSelected(menuItem);
        }
        return true;
    }

    public void onDestroy() {
        if (!(callbackCall == null || callbackCall.isCanceled())) {
            this.callbackCall.cancel();
        }
        lytShimmer.stopShimmer();
        if (adsManager != null) {
            adsManager.destroyBannerAd();
        }
        super.onDestroy();
    }


    @Override
    protected void onResume() {
        super.onResume();

    }

    @Override
    protected void onPause() {
        super.onPause();
    }

}
