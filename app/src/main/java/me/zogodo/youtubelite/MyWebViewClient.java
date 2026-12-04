package me.zogodo.youtubelite;

import android.annotation.TargetApi;
import android.graphics.Bitmap;
import android.os.Build;
import android.util.Log;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayInputStream;

/**
 * Created by zogod on 17/2/19.
 */
public class MyWebViewClient extends WebViewClient
{
    MyWebView mywebview;

    public MyWebViewClient(MyWebView mywebview)
    {
        this.mywebview = mywebview;
    }

    @Override
    public void doUpdateVisitedHistory(WebView view, String url, boolean isReload)
    {
        //正常情况下youtube点击视频播放时,仅仅是修改了url,并不能触发shouldOverrideUrlLoading()
        //此时的网页变化是由js修改的,安卓无法介入,view.stopLoading()没用.
        //解决办法时把所有<a>的taget都改成_blank,使用新窗口打开.
        Log.e("zzz " + mywebview.hashCode(), "doUpdateVisitedHistory " + url);
        super.doUpdateVisitedHistory(view, url, isReload);
    }

    @Override
    @TargetApi(Build.VERSION_CODES.N)
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req)
    {
        Log.e("zzz " + mywebview.hashCode(), "shouldOverrideUrlLoading " + req.getUrl().toString());
        return false;
    }

    // 广告相关请求的 URL 匹配子串(第一层拦截,返回空响应中断广告脚本/图片/上报)
    // NOTE: 不要加 youtubei/v1/player 等会影响页面正常功能的接口;
    //       也不要加 xvideos/pornhub 的媒体CDN(xvideos-cdn.com、phncdn.com、cdn77.org 等)
    private static final String[] adUrlPatterns = {
            // ---- YouTube ----
            "googleads.g.doubleclick.net",
            "pubads.g.doubleclick.net",
            "adservice.google.com",
            "doubleclick.net",                    // googleads.g / pubads.g / securepubads.g / partnerad 等全部 Google 广告服务器
            "googlesyndication.com",              // pagead2(广告JS) / tpc(广告图片) / adservice
            "googleadservices.com",
            "googletagservices.com",
            "youtube.com/ad_companion",
            "/get_midroll_",                       // 老的片头/片中广告接口
            "youtube.com/pagead/",
            "youtube.com/api/stats/ads",
            "youtube.com/youtubei/v1/player/ad_break",
            "ads.youtube.com",
            "youtube.com/api/stats/qoe",

            // XVideos 和 Pornhub 共用的广告网络
            "trafficjunky.net",
            "exoclick.com",
            "juicyads.com",
            "adserver.",

            /*
            // ---- XVideos / Pornhub 专用广告域名 ----
            "ads.xvideos.com",
            "xvideos.com/ads",                     // xvideos 站内广告位/接口
            "ads.pornhub.com",
            "pornhub.com/ads/",
            "pornhub.com/ad/",                     // 广告跳转
            "pornhub.com/api/v1/ad",               // 站内广告接口

            // ---- 这两家常用的第三方广告网络(两者共用) ----
            "trafficjunky.net",                    // Pornhub 系(TrafficJunky)广告调度
            "trafficjunky.com",
            "tsyndicate.com",                      // TrafficJunky 流量
            "realsrv.com",                         // TrafficJunky 广告素材
            "realsrvcdn.com",
            "adtng.com",                           // TrafficJunky 广告素材CDN
            "exoclick.com",                        // XVideos 系广告
            "exosrv.com",
            "exdynsrv.com",
            "mxcontent.net",                       // exoclick 广告素材CDN
            "juicyads.com",
            "adnium.com",                          // 弹窗(popunder)
            "popads.net",                          // 弹窗
            "popcash.net",
            "ero-advertising.com",
            "adserver.",                           // 常见广告服务器主机名前缀
            "clickadu.com",
            "hilltopads.net",
            "adsterra.com",

            // ---- 常见程序化广告/追踪(通用) ----
            "adnxs.com",
            "bidswitch.net",
            "rubiconproject.com",
            "pubmatic.com",
            "openx.net",
            "criteo.com",
            "taboola.com",
            "outbrain.com",
            "smartadserver.com",
            "adform.net",
            "casalemedia.com",
            "sharethrough.com",
            "yieldmo.com",
            "spotxchange.com",
            "springserve.com",
            "teads.tv",
            "amazon-adsystem.com",
            "media.net"
            */
    };

    @Override
    public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
        String url = request.getUrl().toString();
        for (String pattern : adUrlPatterns) {
            if (url.contains(pattern)) {
                // 拦截广告请求,返回空响应
                return new WebResourceResponse("text/plain", "utf-8",
                        new ByteArrayInputStream("".getBytes()));
            }
        }
        return super.shouldInterceptRequest(view, request);
    }

    public void onPageStarted(WebView view, String url, Bitmap favicon)
    {
        Log.e("zzz " + mywebview.hashCode(), "onPageStarted " + url);

        String domain = url.replaceAll("https?://(www.)?([^/]+).*", "$2");
        String cookieStr = CookieTool.ReadCookie(MainActivity.me, domain);
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setCookie(url, cookieStr);

        //视频页/短视频页是新WebView冷打开,没有用户手势,YouTube会静音自动播放;
        //尽早开始轮询"点按取消静音"提示,出现后注入真实触摸解除(等效用户手点)
        if (url != null && (url.contains("/watch") || url.contains("/shorts")))
        {
            this.mywebview.StartUnmuteTapPolling();
        }

        super.onPageStarted(view, url, favicon);
    }

    @Override
    public void onLoadResource(WebView view, String url)
    {
        super.onLoadResource(view, url);
    }

    private static final String INJECT_OK = "\"ZL_OK\"";   /* evaluateJavascript 返回的是 JSON 字符串 */
    private static final int INJECT_MAX_RETRY = 2;

    /* 注入 myjs.js。
       不能用 loadUrl("javascript:...")：那是 URL 通道，会做百分号解码，
       而且脚本抛异常时没有任何反馈。evaluateJavascript 能把执行结果带回来：
       末尾的 'ZL_OK' 能返回说明整段跑完；返回 null 说明中途抛异常或语法错误。
       onPageFinished 在重定向/连续导航时可能滞后触发，所以先校验当前 URL，
       失败再有限次重试。 */
    private void injectMyJs(final WebView view, final String finishedUrl, final int retry)
    {
        if (MyWebView.myJs == null || MyWebView.myJs.length() == 0)
        {
            Log.e("zzz " + mywebview.hashCode(), "inject skipped, myJs is empty");
            return;
        }
        String currentUrl = view.getUrl();
        if (finishedUrl != null && currentUrl != null && !sameDocument(currentUrl, finishedUrl))
        {
            /* 页面已经跳到别的地址，这次要注入的文档已不存在，丢弃 */
            Log.e("zzz " + mywebview.hashCode(), "inject skipped, url changed: "
                    + finishedUrl + " -> " + currentUrl);
            return;
        }
        view.evaluateJavascript(MyWebView.myJs + "\n;" + ADULT_SITE_AD_FILTER_JS + "\n;'ZL_OK';", null);
    }

    /* 只在这两个站点上隐藏常见广告位容器(请求层拦截之外的兜底)。
       CSS 属性选择器统一用单引号,避免在 Java 字符串里反复转义双引号 */
    private static final String ADULT_SITE_AD_FILTER_JS = "(function(){"
            + "var h=location.hostname.toLowerCase();"
            + "var xv='xvideos.com',ph='pornhub.com';"
            + "if(!(h===xv||h.endsWith('.'+xv)||h===ph||h.endsWith('.'+ph)))return;"
            + "var s=\"[id^='ad' i],[class*='-ad-' i],[class*='advert' i],[id*='advert' i],"
            + "iframe[src*='trafficjunky'],iframe[src*='exoclick'],iframe[src*='juicyads'],"
            + "[class*='ad-link'],[id*='adcontainer' i],[class*='ad-container' i]\";"
            + "var style=document.createElement('style');"
            + "style.textContent=s+'{display:none!important;visibility:hidden!important}';"
            + "(document.head||document.documentElement).appendChild(style);"
            + "})();";

    /* 去掉 #锚点再比较，避免因 fragment 不同误判为换页 */
    private static boolean sameDocument(String a, String b)
    {
        if (a == null || b == null)
        {
            return a == b;
        }
        int ia = a.indexOf('#');
        int ib = b.indexOf('#');
        if (ia >= 0) a = a.substring(0, ia);
        if (ib >= 0) b = b.substring(0, ib);
        return a.equals(b);
    }

    @TargetApi(Build.VERSION_CODES.KITKAT)
    public void onPageFinished(WebView view, String url)
    {
        Log.e("zzz " + mywebview.hashCode(), "onPageFinished " + url);
        injectMyJs(view, url, INJECT_MAX_RETRY);
        this.mywebview.injectCSS();

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        String cookieStr = cookieManager.getCookie(url);
        String domain = url.replaceAll("https?://(www.)?([^/]+).*", "$2");
        CookieTool.SaveCookie(MainActivity.me, cookieStr, domain);

        //打开视频/短视频页后就更新媒体通知的标题/频道名/封面(不用等退到后台)
        //myjs.js 是通过 evaluateJavascript 异步注入执行的,所以稍等片刻再取,取不到则在方法内部重试
        if (url != null && (url.contains("/watch") || url.contains("/shorts")))
        {
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable()
            {
                @Override
                public void run()
                {
                    mywebview.UpdateMediaInfoFromPage(3);
                }
            }, 600);
        }

        super.onPageFinished(view, url);
    }

}
