package com.app.bloggernewsapp400.activity;

import static com.app.bloggernewsapp400.util.Constant.POST_ORDER;

import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewStub;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.OnBackPressedDispatcher;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.app.bloggernewsapp400.Config;
import com.app.bloggernewsapp400.R;
import com.app.bloggernewsapp400.adapter.AdapterCategoryList;
import com.app.bloggernewsapp400.adapter.AdapterRelated;
import com.app.bloggernewsapp400.callback.CallbackPost;
import com.app.bloggernewsapp400.callback.CallbackPostDetail;
import com.app.bloggernewsapp400.database.prefs.AdsPref;
import com.app.bloggernewsapp400.database.prefs.SharedPref;
import com.app.bloggernewsapp400.database.sqlite.DbFavorite;
import com.app.bloggernewsapp400.model.Post;
import com.app.bloggernewsapp400.rest.RestAdapter;
import com.app.bloggernewsapp400.util.AdsManager;
import com.app.bloggernewsapp400.util.AppBarLayoutBehavior;
import com.app.bloggernewsapp400.util.Constant;
import com.app.bloggernewsapp400.util.Tools;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ActivityPostDetail extends AppCompatActivity {

    private Call<CallbackPostDetail> callbackCall = null;
    private final ArrayList<Object> feedItems = new ArrayList<>();
    private View lytMainContent;
    private View lytUncategorized;
    RecyclerView recyclerView;
    ImageButton btnFavorite;
    ImageButton btnFontSize;
    ImageButton btnOverflow;
    TextView txtTitle, txtDate, txtAlphabet;
    LinearLayout lytDate;
    ImageView imgDate;
    ImageView primaryImage;
    RelativeLayout lytPrimaryImage;
    private WebView webView;
    LinearLayout customView;
    FrameLayout fullScreenView;
    CoordinatorLayout parentView;
    private ShimmerFrameLayout lytShimmer;
    private SwipeRefreshLayout swipeRefreshLayout;
    String originalHtmlData;
    DbFavorite dbFavorite;
    private String singleChoiceSelected;
    SharedPref sharedPref;
    String label;
    LinearLayout lytImage;
    AdsManager adsManager;
    AdsPref adsPref;
    BottomNavigationView navigation;
    Tools tools;
    String postId;
    OnBackPressedDispatcher onBackPressedDispatcher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Tools.getTheme(this);
        setContentView(R.layout.activity_post_detail);
        sharedPref = new SharedPref(this);
        adsPref = new AdsPref(this);
        adsManager = new AdsManager(this);
        tools = new Tools(this);
        Tools.setNavigation(this);
        setupFooterNavigation();
        Tools.setupAppDetailBarLayout(this);

        postId = getIntent().getStringExtra(Constant.EXTRA_ID);

        adsManager.loadBannerAd(adsPref.getIsBannerPostDetails());
        adsManager.loadInterstitialAd(adsPref.getIsInterstitialPostDetails(), 1);

        dbFavorite = new DbFavorite(this);
        AppBarLayout appBarLayout = findViewById(R.id.appBarLayout);
        ((CoordinatorLayout.LayoutParams) appBarLayout.getLayoutParams()).setBehavior(new AppBarLayoutBehavior());

        swipeRefreshLayout = findViewById(R.id.swipe_refresh_layout);
        swipeRefreshLayout.setColorSchemeResources(R.color.color_light_primary);
        swipeRefreshLayout.setRefreshing(false);

        lytMainContent = findViewById(R.id.lyt_main_content);
        lytUncategorized = findViewById(R.id.view_uncategorized);
        lytShimmer = findViewById(R.id.shimmer_view_container);
        parentView = findViewById(R.id.coordinatorLayout);

        lytImage = findViewById(R.id.lyt_image);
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

        recyclerView = findViewById(R.id.recycler_view_category);
        webView = findViewById(R.id.content);
        customView = findViewById(R.id.custom_view);
        fullScreenView = findViewById(R.id.full_screen_view);
        primaryImage = findViewById(R.id.primary_image);
        lytPrimaryImage = findViewById(R.id.lytPrimaryImage);
        txtTitle = findViewById(R.id.txt_title);
        txtAlphabet = findViewById(R.id.txt_alphabet);
        imgDate = findViewById(R.id.ic_date);
        txtDate = findViewById(R.id.txt_date);
        lytDate = findViewById(R.id.lyt_date);

        btnFavorite = findViewById(R.id.btn_favorite);
        btnFontSize = findViewById(R.id.btn_font_size);
        btnOverflow = findViewById(R.id.btn_overflow);

        requestAction();

        swipeRefreshLayout.setOnRefreshListener(() -> {
            swipeProgress(true);
            new Handler().postDelayed(() -> swipeProgress(false), 1000);
        });

        setupToolbar();
        initShimmerLayout();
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
        // An article detail belongs to the News tab.
        int newsItemId = sharedPref.getIsShowPageMenu() ? R.id.navigation_category : R.id.navigation_category;
        navigation.setSelectedItemId(newsItemId);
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
                adsManager.destroyBannerAd();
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
        this.callbackCall = RestAdapter.createApiPostDetail(sharedPref.getBloggerId(), "posts", postId).getPostDetail(apiKey);
        this.callbackCall.enqueue(new Callback<>() {
            public void onResponse(@NonNull Call<CallbackPostDetail> call, @NonNull Response<CallbackPostDetail> response) {
                CallbackPostDetail resp = response.body();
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

            public void onFailure(@NonNull Call<CallbackPostDetail> call, @NonNull Throwable th) {
                Log.e("onFailure", "onFailure: " + th.getMessage());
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
        View lyt_failed = findViewById(R.id.lyt_failed_home);
        ((TextView) findViewById(R.id.failed_message)).setText(message);
        if (show) {
            lyt_failed.setVisibility(View.VISIBLE);
        } else {
            lyt_failed.setVisibility(View.GONE);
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

    private void displayData(CallbackPostDetail post) {

        Document htmlData = Jsoup.parse(post.content);
        Elements elements = htmlData.select("img[src]");
        String firstImageUrl = elements.isEmpty() ? "" : elements.first().attr("src").trim();
        boolean hasMainImage = !firstImageUrl.isEmpty();

        if (hasMainImage) {
            Glide.with(this)
                    .load(firstImageUrl.replace(" ", "%20"))
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .placeholder(R.drawable.bg_button_transparent)
                    .centerCrop()
                    .into(primaryImage);
            primaryImage.setVisibility(View.VISIBLE);
            txtAlphabet.setVisibility(View.GONE);

            primaryImage.setOnClickListener(v -> {
                Intent intent = new Intent(getApplicationContext(), ActivityImageDetail.class);
                intent.putExtra("image", firstImageUrl);
                startActivity(intent);
                showInterstitialAd();
            });
        } else {
            primaryImage.setVisibility(View.GONE);
            txtAlphabet.setVisibility(View.GONE);
        }

        if (Config.FIRST_POST_IMAGE_AS_MAIN_IMAGE && hasMainImage) {
            Element element = elements.first();
            if (element != null) {
                element.remove();
            }
            lytPrimaryImage.setVisibility(View.VISIBLE);
            lytImage.setVisibility(View.VISIBLE);
        } else {
            lytPrimaryImage.setVisibility(View.GONE);
            lytImage.setVisibility(View.GONE);
        }
        originalHtmlData = htmlData.toString();

        txtTitle.setText(post.title);

        if (sharedPref.showPostDate()) {
            if (Config.ENABLE_NEW_APP_DESIGN) {
                imgDate.setVisibility(View.GONE);
            } else {
                imgDate.setVisibility(View.VISIBLE);
            }
            txtDate.setText(Tools.convertDateTime(post.published, Constant.DATE_FORMATTED));
            lytDate.setVisibility(View.VISIBLE);
        } else {
            lytDate.setVisibility(View.GONE);
        }

        Tools.displayPostDescription(this, webView, originalHtmlData, customView, fullScreenView, sharedPref);

        recyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        AdapterCategoryList adapter = new AdapterCategoryList(this, post.labels);
        recyclerView.setAdapter(adapter);
        adapter.setOnItemClickListener((view, items, position) -> {
            Intent intent = new Intent(getApplicationContext(), ActivityCategoryDetail.class);
            intent.putExtra(Constant.EXTRA_OBJC, items.get(position));
            startActivity(intent);
            adsManager.destroyBannerAd();
        });

        if (!post.labels.isEmpty()) {
            if (post.labels.get(0).contains("[") && post.labels.get(0).contains("]")) {
                label = post.labels.get(0).replace("[", "").replace("]", "");
            } else {
                label = post.labels.get(0);
            }
            lytUncategorized.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);

            if (sharedPref.showRelatedPosts()) {
                requestRelatedAPI(label);
            } else {
                findViewById(R.id.viewRelatedPosts).setVisibility(View.GONE);
            }
        } else {
            lytUncategorized.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        }

        if (sharedPref.getIsDarkTheme()) {
            lytUncategorized.setBackgroundResource(R.drawable.bg_chips_dark);
            imgDate.setColorFilter(ContextCompat.getColor(this, R.color.color_dark_icon), PorterDuff.Mode.SRC_IN);
        } else {
            lytUncategorized.setBackgroundResource(R.drawable.bg_chips_default);
            imgDate.setColorFilter(ContextCompat.getColor(this, R.color.color_light_icon), PorterDuff.Mode.SRC_IN);
        }

        addToFavorite(post);

        Tools.setNativeAdStyle(ActivityPostDetail.this, findViewById(R.id.native_ad_view), adsPref.getNativeAdStylePostDetails());
        adsManager.loadNativeAd(adsPref.getIsNativePostDetails(), adsPref.getNativeAdStylePostDetails());

    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        webView.restoreState(savedInstanceState);
    }

    public void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        Tools.setupToolbar(this, toolbar, "", true);
        ((TextView) findViewById(R.id.toolbar_title)).setText("");
        if (Config.ENABLE_NEW_APP_DESIGN) {
            if (sharedPref.getIsDarkTheme()) {
                btnFontSize.setColorFilter(ContextCompat.getColor(this, R.color.color_dark_icon), PorterDuff.Mode.SRC_IN);
                btnFavorite.setColorFilter(ContextCompat.getColor(this, R.color.color_dark_icon), PorterDuff.Mode.SRC_IN);
                btnOverflow.setColorFilter(ContextCompat.getColor(this, R.color.color_dark_icon), PorterDuff.Mode.SRC_IN);
            } else {
                btnFontSize.setColorFilter(ContextCompat.getColor(this, R.color.color_light_icon), PorterDuff.Mode.SRC_IN);
                btnFavorite.setColorFilter(ContextCompat.getColor(this, R.color.color_light_icon), PorterDuff.Mode.SRC_IN);
                btnOverflow.setColorFilter(ContextCompat.getColor(this, R.color.color_light_icon), PorterDuff.Mode.SRC_IN);
            }
        }
    }

    public void onFavoriteClicked(String id, String title, List<String> category, String content, String published) {
        List<Post> posts = dbFavorite.getFavRow(postId);
        if (posts.isEmpty()) {
            dbFavorite.AddToFavorite(new Post(id, title, category, content, published));
            Snackbar.make(parentView, R.string.msg_favorite_added, Snackbar.LENGTH_SHORT).show();
            btnFavorite.setImageResource(R.drawable.ic_menu_favorite);
        } else {
            if (posts.get(0).getId().equals(postId)) {
                dbFavorite.RemoveFav(new Post(id));
                Snackbar.make(parentView, R.string.msg_favorite_removed, Snackbar.LENGTH_SHORT).show();
                btnFavorite.setImageResource(R.drawable.ic_menu_favorite_outline);
            }
        }
    }

    public void addToFavorite(CallbackPostDetail post) {
        List<Post> data = dbFavorite.getFavRow(postId);
        if (data.isEmpty()) {
            btnFavorite.setImageResource(R.drawable.ic_menu_favorite_outline);
        } else {
            if (data.get(0).getId().equals(postId)) {
                btnFavorite.setImageResource(R.drawable.ic_menu_favorite);
            }
        }

        btnFavorite.setOnClickListener(v -> onFavoriteClicked(post.id, post.title, post.labels, post.content, post.published));

        btnFontSize.setOnClickListener(v -> {
            String[] items = getResources().getStringArray(R.array.dialog_font_size);
            singleChoiceSelected = items[sharedPref.getFontSize()];
            int itemSelected = sharedPref.getFontSize();
            new MaterialAlertDialogBuilder(ActivityPostDetail.this)
                    .setTitle(getString(R.string.title_dialog_font_size))
                    .setSingleChoiceItems(items, itemSelected, (dialogInterface, i) -> singleChoiceSelected = items[i])
                    .setPositiveButton(R.string.dialog_option_ok, (dialogInterface, i) -> {
                        int selectedIndex = Arrays.asList(items).indexOf(singleChoiceSelected);
                        sharedPref.updateFontSize(selectedIndex >= 0 ? selectedIndex : 2);
                        Tools.applyWebViewTextSize(webView, sharedPref);
                        dialogInterface.dismiss();
                    })
                    .show();
        });

        btnOverflow.setOnClickListener(view -> tools.showBottomSheetDialog(parentView, post.id, post.title, post.labels, post.content, post.published, post.url, true, false));

    }

    @Override
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        if (menuItem.getItemId() == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed();
        } else {
            return super.onOptionsItemSelected(menuItem);
        }
        return true;
    }

    private void requestRelatedAPI(String category) {
        TextView txtRelated = findViewById(R.id.txt_related);
        RelativeLayout lytRelated = findViewById(R.id.lyt_related);
        RecyclerView recyclerViewRelated = findViewById(R.id.recycler_view_related);
        recyclerViewRelated.setLayoutManager(new StaggeredGridLayoutManager(1, StaggeredGridLayoutManager.VERTICAL));
        recyclerViewRelated.setNestedScrollingEnabled(false);
        AdapterRelated adapterRelated = new AdapterRelated(this, recyclerViewRelated, feedItems);
        recyclerViewRelated.setAdapter(adapterRelated);

        List<String> apiKeys = Arrays.asList(sharedPref.getAPIKey().replace(", ", ",").split(","));
        int totalKeys = (apiKeys.size() - 1);
        String apiKey;
        if (sharedPref.getApiKeyPosition() > totalKeys) {
            apiKey = apiKeys.get(0);
            sharedPref.updateApiKeyPosition(0);
        } else {
            apiKey = apiKeys.get(sharedPref.getApiKeyPosition());
        }

        Call<CallbackPost> callbackCallRelated = RestAdapter.createApiPosts(sharedPref.getBloggerId()).getRelatedPosts(category, POST_ORDER, apiKey);
        callbackCallRelated.enqueue(new Callback<>() {
            public void onResponse(@NonNull Call<CallbackPost> call, @NonNull Response<CallbackPost> response) {
                CallbackPost resp = response.body();
                if (resp != null) {
                    txtRelated.setText(getString(R.string.txt_related));
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        lytRelated.setVisibility(View.VISIBLE);
                    }, 2000);
                    adapterRelated.insertData(resp.items);
                    adapterRelated.setOnItemClickListener((view, obj, position) -> {
                        Intent intent = new Intent(getApplicationContext(), ActivityPostDetail.class);
                        intent.putExtra(Constant.EXTRA_ID, obj.id);
                        startActivity(intent);
                        sharedPref.savePostId(obj.id);
                        adsManager.destroyBannerAd();
                        showInterstitialAd();
                    });

                    adapterRelated.setOnItemOverflowClickListener((view, obj, position) -> tools.showBottomSheetDialog(parentView, obj.id, obj.title, obj.labels, obj.content, obj.published, obj.url, false, false));

                    if (resp.items.size() == 1) {
                        txtRelated.setText("");
                        lytRelated.setVisibility(View.GONE);
                    }
                } else {
                    onFailRequest();
                }
            }

            public void onFailure(@NonNull Call<CallbackPost> call, @NonNull Throwable th) {
                Log.e("onFailure", "onFailure: " + th.getMessage());
                if (!call.isCanceled()) {
                    onFailRequest();
                }
            }
        });
    }

    private void showInterstitialAd() {
        if (adsPref.getInterstitialAdCounter() >= adsPref.getInterstitialAdInterval()) {
            adsPref.updateInterstitialAdCounter(1);
            adsManager.showInterstitialAd();
        } else {
            adsPref.updateInterstitialAdCounter(adsPref.getInterstitialAdCounter() + 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        adsManager.resumeBannerAd(adsPref.getIsBannerPostDetails());
    }

    public void onDestroy() {
        super.onDestroy();
        if (!(callbackCall == null || callbackCall.isCanceled())) {
            this.callbackCall.cancel();
        }
        lytShimmer.stopShimmer();
        adsManager.destroyBannerAd();
    }

    private void initShimmerLayout() {
        ViewStub stub = findViewById(R.id.lytShimmerView);
        if (Config.ENABLE_NEW_APP_DESIGN) {
            if (!Config.FIRST_POST_IMAGE_AS_MAIN_IMAGE) {
                stub.setLayoutResource(R.layout.shimmer_new_post_detail);
            } else {
                stub.setLayoutResource(R.layout.shimmer_new_post_detail_primary);
            }
        } else {
            if (!Config.FIRST_POST_IMAGE_AS_MAIN_IMAGE) {
                stub.setLayoutResource(R.layout.shimmer_post_detail);
            } else {
                stub.setLayoutResource(R.layout.shimmer_post_detail_primary);
            }
        }
        stub.inflate();
    }

}
