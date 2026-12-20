package home.hmvueblog.web.util;

/**
 * 이메일 일부 가리기 (공개 화면에 작성자 이메일을 보여줄 때 사용)
 *
 *   limhunmuk@gmail.com → lim******@gmail.com
 *   abcd@naver.com      → ab**@naver.com
 *   ab@x.com            → a*@x.com
 *   (이메일 형식이 아니면 전체 문자열에 같은 규칙 적용)
 */
public final class EmailMasker {

    private EmailMasker() {
    }

    public static String mask(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        int at = email.indexOf('@');
        String local = at > 0 ? email.substring(0, at) : email;
        String domain = at > 0 ? email.substring(at) : "";

        int visible = local.length() <= 2 ? 1 : (local.length() <= 4 ? 2 : 3);
        return local.substring(0, visible) + "*".repeat(local.length() - visible) + domain;
    }
}
