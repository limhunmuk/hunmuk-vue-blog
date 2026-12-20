package home.hmvueblog.web.api.service;

import home.hmvueblog.domain.common.enums.StatusCode;
import home.hmvueblog.domain.common.enums.YNCode;
import home.hmvueblog.domain.notice.NoticeRepository;
import home.hmvueblog.domain.notice.dto.NoticeDetailDto;
import home.hmvueblog.web.util.EmailMasker;
import home.hmvueblog.domain.notice.dto.NoticeFormDto;
import home.hmvueblog.domain.notice.dto.NoticeSearchDto;
import home.hmvueblog.domain.notice.entity.Notice;
import home.hmvueblog.domain.post.PostRepository;
import home.hmvueblog.domain.post.dto.PostDetailDto;
import home.hmvueblog.domain.post.dto.PostSearchDto;
import home.hmvueblog.domain.postcomment.PostCommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticeService {

    private final NoticeRepository noticeRepository;

    /**
     * 공지사항 목록 조회
     * @param condition
     * @return
     */
    public Page<?> searchNoticeList(NoticeSearchDto condition){
        Page<NoticeDetailDto> list = noticeRepository.searchNoticeList(condition);
        list.forEach(this::maskWriter);
        return list;
    }

    /**
     * 공지사항 상세 조회
     * @param condition
     * @return
     */
    public NoticeDetailDto searchNoticeDetail(NoticeSearchDto condition){
        return maskWriter(noticeRepository.searchNoticeDetail(condition));
    }

    /**
     * 공지사항 상세 조회 + 조회수 1 증가
     * 조회수를 먼저 올린 뒤 조회하므로 응답에 증가된 조회수가 담김
     * @param condition
     * @return
     */
    @Transactional
    public NoticeDetailDto viewNoticeDetail(NoticeSearchDto condition){
        noticeRepository.increaseViewCnt(condition.getId());
        return maskWriter(noticeRepository.searchNoticeDetail(condition));
    }

    /**
     * 공지사항 등록
     * @param noticeForm
     * @retur
     */
    @Transactional
    public Notice saveNotice(NoticeFormDto noticeForm) {

        Notice notice = noticeForm.toEntity();
        return noticeRepository.save(notice);
    }

    /**
     * 공지사항 수정
     * @param noticeForm
     * @return
     */
    @Transactional
    public Notice updateNotice(String id, NoticeFormDto noticeForm) {

        Notice notice = noticeRepository.findById(Long.valueOf(id))
                .orElseThrow(() -> new IllegalArgumentException("공지사항이 존재하지 않습니다."));

        notice.updateNotice(
                noticeForm.getTitle(),
                noticeForm.getContent(),
                StatusCode.ACTIVE,
                noticeForm.getImportantYn() == YNCode.Y ? YNCode.Y : YNCode.N, // 중요공지 여부 (미전송 시 N)
                null
        );

        return notice;
    }

    /**
     * 공지사항 삭제
     * @param id
     */
    @Transactional // 클래스가 readOnly 라서 없으면 삭제가 DB 에 반영되지 않음
    public void deleteNotice(Long id) {

        Notice notice = noticeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("공지사항이 존재하지 않습니다."));

        notice.markDeleted(); // 소프트 삭제 (delYn = Y)
    }

    /** 작성자 이메일은 가려서 내려줌 */
    private NoticeDetailDto maskWriter(NoticeDetailDto notice) {
        if (notice != null) {
            notice.setWriterEmail(EmailMasker.mask(notice.getRegId()));
        }
        return notice;
    }
}
