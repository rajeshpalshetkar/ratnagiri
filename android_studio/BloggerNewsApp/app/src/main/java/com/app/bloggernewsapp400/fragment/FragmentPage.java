package com.app.bloggernewsapp400.fragment;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.app.bloggernewsapp400.R;
import com.app.bloggernewsapp400.activity.ActivityPageDetail;
import com.app.bloggernewsapp400.adapter.AdapterPage;
import com.app.bloggernewsapp400.callback.CallbackPage;
import com.app.bloggernewsapp400.database.prefs.SharedPref;
import com.app.bloggernewsapp400.model.Post;
import com.app.bloggernewsapp400.model.InformationPage;
import com.app.bloggernewsapp400.model.InformationPages;
import com.app.bloggernewsapp400.callback.CallbackConfig;
import com.google.gson.Gson;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import com.app.bloggernewsapp400.rest.RestAdapter;
import com.app.bloggernewsapp400.util.Constant;
import com.app.bloggernewsapp400.util.Tools;
import com.facebook.shimmer.ShimmerFrameLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FragmentPage extends Fragment {

    private View rootView;
    private RecyclerView recyclerView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private AdapterPage adapterPage;
    private ShimmerFrameLayout lytShimmer;
    private Call<CallbackPage> callbackCall = null;
    List<Post> posts = new ArrayList<>();
    SharedPref sharedPref;
    Activity activity;
    private InformationPages informationPagesConfig;
    private boolean useConfiguredPages = false;
    private final Map<String, Post> configuredPageResults = new HashMap<>();
    private List<InformationPage> enabledConfiguredPages = new ArrayList<>();
    private final Map<String, String> configuredPageIcons = new HashMap<>();

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        activity = (Activity) context;
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_page, container, false);
        sharedPref = new SharedPref(activity);
        loadInformationPagesConfig();
        if (useConfiguredPages) sharedPref.resetPageToken();
        recyclerView = rootView.findViewById(R.id.recycler_view);
        lytShimmer = rootView.findViewById(R.id.shimmer_view_container);
        swipeRefreshLayout = rootView.findViewById(R.id.swipe_refresh_layout);
        swipeRefreshLayout.setColorSchemeResources(R.color.color_light_primary);

        recyclerView = rootView.findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new StaggeredGridLayoutManager(1, StaggeredGridLayoutManager.VERTICAL));

        //set data and list adapter
        adapterPage = new AdapterPage(activity, recyclerView, posts);
        adapterPage.setInformationPageIcons(configuredPageIcons);
        recyclerView.setAdapter(adapterPage);

        adapterPage.setOnItemClickListener((view, obj, position) -> {
            Intent intent = new Intent(activity, ActivityPageDetail.class);
            intent.putExtra("id", obj.id);
            intent.putExtra("title", obj.title);
            startActivity(intent);
        });

        adapterPage.setOnLoadMoreListener(current_page -> {
            if (sharedPref.getPageToken() != null) {
                requestAction();
            } else {
                adapterPage.setLoaded();
            }
        });

        // on swipe list
        swipeRefreshLayout.setOnRefreshListener(() -> {
            if (callbackCall != null && callbackCall.isExecuted()) callbackCall.cancel();
            adapterPage.resetListData();
            configuredPageResults.clear();
            sharedPref.resetPageToken();
            if (useConfiguredPages && enabledConfiguredPages.isEmpty()) {
                swipeProgress(false);
                showNoItemView(true);
            } else {
                requestAction();
            }
        });

        if (useConfiguredPages && enabledConfiguredPages.isEmpty()) {
            swipeProgress(false);
            showNoItemView(true);
        } else {
            requestAction();
        }

        return rootView;
    }

    private void requestAction() {
        showFailedView(false, "");
        showNoItemView(false);
        if (sharedPref.getPageToken() == null) {
            swipeProgress(true);
        } else {
            adapterPage.setLoading();
        }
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
        this.callbackCall = RestAdapter.createApiPosts(sharedPref.getBloggerId()).getPages(apiKey, 100, sharedPref.getPageToken());
        this.callbackCall.enqueue(new Callback<CallbackPage>() {
            public void onResponse(@NonNull Call<CallbackPage> call, @NonNull Response<CallbackPage> response) {
                CallbackPage resp = response.body();
                if (resp != null) {
                    String token = resp.nextPageToken;
                    if (useConfiguredPages) {
                        collectConfiguredPages(resp.items);
                        if (token != null && !hasAllConfiguredPages()) {
                            sharedPref.updatePageToken(token);
                            sharedPref.updateRetryToken(0);
                            requestPostAPI();
                        } else {
                            sharedPref.resetPageToken();
                            displayConfiguredPages();
                            sharedPref.updateRetryToken(0);
                        }
                    } else {
                        displayApiResult(resp.items);
                        if (token != null) {
                            sharedPref.updatePageToken(token);
                        } else {
                            sharedPref.resetPageToken();
                        }
                        sharedPref.updateRetryToken(0);
                    }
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

            public void onFailure(@NonNull Call<CallbackPage> call, @NonNull Throwable th) {
                Log.e("onFailure", "" + th.getMessage());
                if (!call.isCanceled()) {
                    onFailRequest();
                }
            }
        });
    }

 
    private void loadInformationPagesConfig() {
        try {
            String json = sharedPref.getLastKnownConfig();
            if (json == null || json.trim().isEmpty()) return;
            CallbackConfig config = new Gson().fromJson(json, CallbackConfig.class);
            if (config == null || config.information_pages == null || !config.information_pages.enabled) return;

            informationPagesConfig = config.information_pages;
            if (informationPagesConfig.pages == null) return;

            useConfiguredPages = true;
            enabledConfiguredPages.clear();
            configuredPageIcons.clear();
            for (InformationPage page : informationPagesConfig.pages) {
                if (page != null && page.enabled && page.id != null && !page.id.trim().isEmpty()) {
                    enabledConfiguredPages.add(page);
                    configuredPageIcons.put(page.id.trim(), page.icon);
                }
            }
            Collections.sort(enabledConfiguredPages, Comparator.comparingInt(page -> page.order));
        } catch (Exception e) {
            Log.e("FragmentPage", "Unable to read information_pages configuration", e);
            useConfiguredPages = false;
            enabledConfiguredPages.clear();
            configuredPageIcons.clear();
        }
    }

    private void collectConfiguredPages(List<Post> items) {
        if (items == null) return;
        for (Post post : items) {
            if (post == null || post.id == null) continue;
            for (InformationPage configured : enabledConfiguredPages) {
                if (configured.id.trim().equals(post.id)) {
                    if (configured.title != null && !configured.title.trim().isEmpty()) {
                        post.title = configured.title;
                    }
                    configuredPageResults.put(post.id, post);
                    break;
                }
            }
        }
    }

    private boolean hasAllConfiguredPages() {
        return configuredPageResults.size() >= enabledConfiguredPages.size();
    }

    private void displayConfiguredPages() {
        List<Post> selected = new ArrayList<>();
        for (InformationPage configured : enabledConfiguredPages) {
            Post post = configuredPageResults.get(configured.id);
            if (post != null) selected.add(post);
        }
        adapterPage.resetListData();
        adapterPage.insertData(selected);
        swipeProgress(false);
        showNoItemView(selected.isEmpty());
    }

    private void displayApiResult(final List<Post> items) {
        adapterPage.insertData(items);
        swipeProgress(false);
        if (items.size() == 0) {
            showNoItemView(true);
        }
    }

    private void onFailRequest() {
        adapterPage.setLoaded();
        swipeProgress(false);
        if (Tools.isConnect(activity)) {
            showFailedView(true, getString(R.string.failed_text));
        } else {
            showFailedView(true, getString(R.string.failed_text));
        }
    }

    private void showFailedView(boolean flag, String message) {
        View lytFailed = rootView.findViewById(R.id.lyt_failed);
        ((TextView) rootView.findViewById(R.id.failed_message)).setText(message);
        if (flag) {
            recyclerView.setVisibility(View.GONE);
            lytFailed.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            lytFailed.setVisibility(View.GONE);
        }
        rootView.findViewById(R.id.failed_retry).setOnClickListener(view -> requestAction());
    }

    private void showNoItemView(boolean show) {
        View lytNoItem = rootView.findViewById(R.id.lyt_no_item);
        ((TextView) rootView.findViewById(R.id.no_item_message)).setText(R.string.no_category_found);
        if (show) {
            recyclerView.setVisibility(View.GONE);
            lytNoItem.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            lytNoItem.setVisibility(View.GONE);
        }
    }

    private void swipeProgress(final boolean show) {
        if (!show) {
            swipeRefreshLayout.setRefreshing(show);
            lytShimmer.setVisibility(View.GONE);
            lytShimmer.stopShimmer();
            return;
        }
        swipeRefreshLayout.post(() -> {
            swipeRefreshLayout.setRefreshing(show);
            lytShimmer.setVisibility(View.VISIBLE);
            lytShimmer.startShimmer();
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (callbackCall != null && callbackCall.isExecuted()) {
            callbackCall.cancel();
        }
        lytShimmer.stopShimmer();
    }

}
