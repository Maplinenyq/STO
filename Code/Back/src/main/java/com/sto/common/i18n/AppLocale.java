package com.sto.common.i18n;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Locale;
import java.util.Map;

/**
 * 请求级语言：前端在 Accept-Language 里带上应用内选中的 locale，
 * 这里转成可直接写进提示词的自然语言名称，供 {{language}} 占位符替换。
 *
 * 只影响 AI 输出语言，不参与 Spring 自身的服务端国际化。
 */
public final class AppLocale {

    /** 中文错误消息 → English */
    private static final Map<String, String> EN = Map.ofEntries(
            Map.entry("成功", "Success"),
            Map.entry("请求参数错误", "Invalid request parameters"),
            Map.entry("未登录或登录已过期", "Not logged in or session expired"),
            Map.entry("没有操作权限", "Permission denied"),
            Map.entry("资源不存在", "Resource not found"),
            Map.entry("服务内部错误", "Internal server error"),
            Map.entry("仅支持 pptx 与 pdf 课件", "Only pptx and pdf courseware are supported"),
            Map.entry("课件大小超出限制", "Courseware file is too large"),
            Map.entry("课件中没有可解析的文本", "No parsable text in the courseware"),
            Map.entry("向量化失败", "Embedding failed"),
            Map.entry("检索失败", "Retrieval failed"),
            Map.entry("请求方法不支持，请检查 GET/POST 是否正确", "Request method not supported, check GET/POST"),
            Map.entry("缺少文件参数：", "Missing file parameter: "),
            Map.entry("用户名或密码错误", "Invalid username or password"),
            Map.entry("不支持的验证码场景", "Unsupported verification code scenario"),
            Map.entry("该手机号已注册，请直接登录", "This phone number is already registered, please log in"),
            Map.entry("该手机号未注册，请先注册账号", "This phone number is not registered, please register first"),
            Map.entry("用户不存在", "User not found"),
            Map.entry("验证码发送过于频繁，请 1 分钟后再试", "Verification code sent too frequently, try again in 1 minute"),
            Map.entry("验证码服务暂不可用，请稍后再试", "Verification service is temporarily unavailable, try again later"),
            Map.entry("验证码已失效，请重新获取", "Verification code expired, please request a new one"),
            Map.entry("验证码错误", "Incorrect verification code"),
            Map.entry("会话不存在或已过期", "Conversation not found or expired"),
            Map.entry("请输入昵称", "Please enter a nickname"),
            Map.entry("课件解析失败", "Courseware parsing failed"));

    /** 中文错误消息 → 日本語 */
    private static final Map<String, String> JA = Map.ofEntries(
            Map.entry("成功", "成功"),
            Map.entry("请求参数错误", "リクエストパラメータが正しくありません"),
            Map.entry("未登录或登录已过期", "未ログインまたはセッションの有効期限が切れました"),
            Map.entry("没有操作权限", "操作権限がありません"),
            Map.entry("资源不存在", "リソースが見つかりません"),
            Map.entry("服务内部错误", "サーバー内部エラー"),
            Map.entry("仅支持 pptx 与 pdf 课件", "対応形式は pptx と pdf のみです"),
            Map.entry("课件大小超出限制", "教材ファイルのサイズが上限を超えています"),
            Map.entry("课件中没有可解析的文本", "教材に解析可能なテキストがありません"),
            Map.entry("向量化失败", "ベクトル化に失敗しました"),
            Map.entry("检索失败", "検索に失敗しました"),
            Map.entry("请求方法不支持，请检查 GET/POST 是否正确", "リクエストメソッド非対応です。GET/POST を確認してください"),
            Map.entry("缺少文件参数：", "ファイルパラメータがありません："),
            Map.entry("用户名或密码错误", "ユーザー名またはパスワードが正しくありません"),
            Map.entry("不支持的验证码场景", "非対応の認証コード種別です"),
            Map.entry("该手机号已注册，请直接登录", "この電話番号は登録済みです。ログインしてください"),
            Map.entry("该手机号未注册，请先注册账号", "この電話番号は未登録です。先に登録してください"),
            Map.entry("用户不存在", "ユーザーが存在しません"),
            Map.entry("验证码发送过于频繁，请 1 分钟后再试", "認証コードの送信が頻繁すぎます。1 分後にお試しください"),
            Map.entry("验证码服务暂不可用，请稍后再试", "認証コードサービスは一時利用できません。しばらくしてからお試しください"),
            Map.entry("验证码已失效，请重新获取", "認証コードの有効期限が切れました。再取得してください"),
            Map.entry("验证码错误", "認証コードが正しくありません"),
            Map.entry("会话不存在或已过期", "セッションが見つからないか有効期限切れです"),
            Map.entry("请输入昵称", "ニックネームを入力してください"),
            Map.entry("课件解析失败", "教材の解析に失敗しました"));

    private AppLocale() {
    }

    /**
     * 统一响应出口用它把中文错误消息按当前语言转换；词典外的消息原样返回（中文兜底）。
     */
    public static String localizeMessage(String message) {
        if (message == null || message.isBlank()) {
            return message;
        }
        String language = languageName();
        Map<String, String> dict = "日本語".equals(language) ? JA : "English".equals(language) ? EN : Map.of();
        if (dict.isEmpty()) {
            return message;
        }
        String exact = dict.get(message);
        if (exact != null) {
            return exact;
        }
        // 带动态后缀的消息（例如「缺少文件参数：file」）按前缀转换
        for (String prefix : PREFIXES) {
            if (message.startsWith(prefix)) {
                String translated = dict.get(prefix);
                if (translated != null) {
                    return translated + message.substring(prefix.length());
                }
            }
        }
        return message;
    }

    private static final java.util.List<String> PREFIXES = java.util.List.of("缺少文件参数：");

    public static String languageName() {
        String tag = null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            String header = request.getHeader("Accept-Language");
            if (header != null && !header.isBlank()) {
                tag = header.split(",")[0].split(";")[0].trim();
            }
        }
        if (tag == null || tag.isBlank()) {
            Locale locale = LocaleContextHolder.getLocale();
            tag = locale == null ? "zh" : locale.getLanguage();
        }
        String lower = tag.toLowerCase(Locale.ROOT);
        if (lower.startsWith("ja")) {
            return "日本語";
        }
        if (lower.startsWith("en")) {
            return "English";
        }
        return "中文";
    }
}
