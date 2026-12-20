package home.hmvueblog.web.api.service;

import home.hmvueblog.domain.chat.dto.ContactRequest;
import home.hmvueblog.web.config.exception.TooManyRequestsException;
import home.hmvueblog.web.util.EmailMasker;
import home.hmvueblog.web.util.SlidingWindowRateLimiter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 챗봇 "문의하기" → 운영자(app.chat.contact-to)에게 메일
 * 답장은 방문자가 적은 이메일로 바로 할 수 있게 Reply-To 지정
 * 메일 발송이 꺼져 있으면(app.mail.enabled=false) 콘솔에만 남기고 sent=false 반환 → 화면에서 메일 주소를 직접 안내
 */
@Slf4j
@Service
public class ContactService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean mailEnabled;
    private final String mailFrom;
    private final String contactTo;
    private final SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(3, Duration.ofHours(1));

    public ContactService(ObjectProvider<JavaMailSender> mailSenderProvider,
                          @Value("${app.mail.enabled:false}") boolean mailEnabled,
                          @Value("${spring.mail.username:}") String mailFrom,
                          @Value("${app.chat.contact-to:}") String contactTo) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailEnabled = mailEnabled;
        this.mailFrom = mailFrom;
        this.contactTo = contactTo;
    }

    public String contactTo() {
        return contactTo;
    }

    /** @return 실제로 메일을 보냈으면 true */
    public boolean send(ContactRequest req, String ip) {
        if (!limiter.tryAcquire(ip == null ? "unknown" : ip)) {
            throw new TooManyRequestsException("문의는 1시간에 3번까지 보낼 수 있어요. 급하시면 " + contactTo + " 로 직접 보내주세요.");
        }

        String subject = "[포트폴리오 문의] " + oneLine(req.name());
        String body = """
                포트폴리오 사이트 챗봇으로 문의가 왔습니다.

                이름   : %s
                이메일 : %s
                시각   : %s
                대화ID : %s

                ----- 문의 내용 -----
                %s
                """.formatted(oneLine(req.name()), req.email(),
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),
                req.conversationId() == null ? "-" : req.conversationId(),
                req.message());

        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (!mailEnabled || sender == null) {
            log.warn("[문의하기] 메일 발송 꺼짐(app.mail.enabled=false) → 콘솔에만 기록. 보낸이={}\n{}",
                    EmailMasker.mask(req.email()), body);
            return false;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            if (mailFrom != null && !mailFrom.isBlank()) {
                message.setFrom(mailFrom);
            }
            message.setTo(contactTo);
            message.setReplyTo(req.email());
            message.setSubject(subject);
            message.setText(body);
            sender.send(message);
            log.info("[문의하기] 메일 발송: 보낸이={}", EmailMasker.mask(req.email()));
            return true;
        } catch (Exception e) {
            log.error("[문의하기] 메일 발송 실패: {}", e.getMessage());
            return false;
        }
    }

    /** 메일 제목 줄바꿈 주입 방지 */
    private static String oneLine(String s) {
        return s.replaceAll("[\\r\\n]+", " ").trim();
    }
}
