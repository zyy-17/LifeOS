package com.lifeos.journal.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lifeos.common.BusinessException;
import com.lifeos.journal.dto.JournalDtos;
import com.lifeos.journal.entity.Journal;
import com.lifeos.journal.mapper.JournalMapper;
import com.lifeos.security.CurrentUserUtil;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class JournalService {
    private static final Set<String> VALID_MOODS = Set.of("HAPPY", "CALM", "NEUTRAL", "LOW", "TIRED");

    // BR-21: 严格 Tiptap 白名单，仅放行基础排版标签，杜绝任何 script / iframe / 事件属性 XSS
    private static final Safelist JOURNAL_SAFELIST = new Safelist()
            .addTags("p", "br", "h1", "h2", "h3", "strong", "b", "em", "i", "u", "s", "ul", "ol", "li", "blockquote", "code", "pre", "hr");

    private final JournalMapper journalMapper;

    public JournalService(JournalMapper journalMapper) {
        this.journalMapper = journalMapper;
    }

    public List<JournalDtos.JournalView> listByMonth(String monthStr) {
        Long userId = CurrentUserUtil.requireUserId();
        YearMonth ym = (monthStr == null || monthStr.isBlank()) ? YearMonth.now() : YearMonth.parse(monthStr.trim());
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        return journalMapper.selectList(new LambdaQueryWrapper<Journal>()
                        .eq(Journal::getUserId, userId)
                        .ge(Journal::getJournalDate, start)
                        .le(Journal::getJournalDate, end)
                        .orderByDesc(Journal::getJournalDate))
                .stream()
                .map(this::toView)
                .toList();
    }

    public JournalDtos.JournalView getByDate(LocalDate date) {
        Long userId = CurrentUserUtil.requireUserId();
        Journal j = journalMapper.selectOne(new LambdaQueryWrapper<Journal>()
                .eq(Journal::getUserId, userId)
                .eq(Journal::getJournalDate, date));
        return j == null ? null : toView(j);
    }

    @Transactional
    public JournalDtos.JournalView upsertByDate(LocalDate date, JournalDtos.JournalRequest req) {
        Long userId = CurrentUserUtil.requireUserId();
        String mood = normalizeMood(req.mood());
        String sanitizedHtml = req.contentHtml() == null ? "" : Jsoup.clean(req.contentHtml(), JOURNAL_SAFELIST);
        LocalDateTime now = LocalDateTime.now();

        Journal existing = journalMapper.selectOne(new LambdaQueryWrapper<Journal>()
                .eq(Journal::getUserId, userId)
                .eq(Journal::getJournalDate, date));

        if (existing == null) {
            Journal j = new Journal();
            j.setUserId(userId);
            j.setJournalDate(date);
            j.setTitle(req.title() == null ? null : req.title().trim());
            j.setContentHtml(sanitizedHtml);
            j.setGains(req.gains());
            j.setShortcomings(req.shortcomings());
            j.setTomorrowPlan(req.tomorrowPlan());
            j.setMood(mood);
            j.setCreatedAt(now);
            j.setUpdatedAt(now);
            journalMapper.insert(j);
            return toView(j);
        } else {
            journalMapper.update(null, new LambdaUpdateWrapper<Journal>()
                    .eq(Journal::getId, existing.getId())
                    .eq(Journal::getUserId, userId)
                    .set(Journal::getTitle, req.title() == null ? null : req.title().trim())
                    .set(Journal::getContentHtml, sanitizedHtml)
                    .set(Journal::getGains, req.gains())
                    .set(Journal::getShortcomings, req.shortcomings())
                    .set(Journal::getTomorrowPlan, req.tomorrowPlan())
                    .set(Journal::getMood, mood)
                    .set(Journal::getUpdatedAt, now));
            return getByDate(date);
        }
    }

    @Transactional
    public void deleteByDate(LocalDate date) {
        Long userId = CurrentUserUtil.requireUserId();
        Journal existing = journalMapper.selectOne(new LambdaQueryWrapper<Journal>()
                .eq(Journal::getUserId, userId)
                .eq(Journal::getJournalDate, date));
        if (existing == null) {
            throw BusinessException.notFound("该日期日记不存在");
        }
        journalMapper.deleteById(existing.getId());
    }

    private String normalizeMood(String raw) {
        if (raw == null || raw.isBlank()) return "CALM";
        String val = raw.trim().toUpperCase(Locale.ROOT);
        if (!VALID_MOODS.contains(val)) {
            throw BusinessException.badRequest("心情状态仅支持 HAPPY、CALM、NEUTRAL、LOW、TIRED");
        }
        return val;
    }

    private JournalDtos.JournalView toView(Journal j) {
        return new JournalDtos.JournalView(
                j.getId(), j.getJournalDate(), j.getTitle(), j.getContentHtml(),
                j.getGains(), j.getShortcomings(), j.getTomorrowPlan(), j.getMood(),
                j.getCreatedAt(), j.getUpdatedAt()
        );
    }
}
