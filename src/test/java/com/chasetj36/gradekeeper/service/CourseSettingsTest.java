package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.dao.CourseDao;
import com.chasetj36.gradekeeper.model.Course;
import com.chasetj36.gradekeeper.model.CourseSettings;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class CourseSettingsTest {
    final List<Long> checked = new ArrayList<>(), changed = new ArrayList<>();
    boolean committed, rolledBack;
    final Connection connection = (Connection) Proxy.newProxyInstance(
            Connection.class.getClassLoader(), new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "getAutoCommit": return true;
                    case "commit": committed = true; return null;
                    case "rollback": rolledBack = true; return null;
                    case "setAutoCommit": case "close": return null;
                    default: throw new UnsupportedOperationException(method.getName());
                }
            });
    BigDecimal highest = new BigDecimal("80");
    final CourseDao dao = new CourseDao() {
        @Override public List<Course> settingsOfTeacher(Connection c, long teacher, Long selected) {
            List<Course> result = new ArrayList<>();
            for (long id : new long[]{1, 2}) {
                if (selected != null && selected != id) continue;
                Course course = new Course();
                course.setId(id); course.setCode("C-" + id);
                course.setMaxScore(new BigDecimal("100"));
                course.setDecimalPlaces(1); course.setPassScore(new BigDecimal("60"));
                result.add(course);
            }
            return result;
        }
        @Override public BigDecimal maxSavedScore(Connection c, long id) { checked.add(id); return highest; }
        @Override public int updateSettings(Connection c, long id, long teacher, BigDecimal max, int decimals, BigDecimal pass) {
            changed.add(id); return 1;
        }
        @Override public List<Long> classIdsOf(Connection c, long id) { return List.of(); }
        @Override public void logSetting(Connection c, long courseId, long classId, String batch,
                                         long teacherId, String before, String after) {
            assertEquals(0, classId);
        }
    };
    final CourseService service = new CourseService(dao, () -> connection);

    CourseSettings form() {
        CourseSettings form = new CourseSettings();
        form.setMaxScore(new BigDecimal("100")); form.setDecimalPlaces(1);
        form.setPassScore(new BigDecimal("65"));
        return form;
    }

    @Test void singleCourseDoesNotInspectOrUpdateOtherCourses() {
        Map<String, Object> result = service.setSettings(8, 2L, form());
        assertEquals(List.of(2L), checked);
        assertEquals(List.of(2L), changed);
        assertEquals(1, result.get("updated"));
        assertTrue(committed);
    }

    @Test void unownedOrMissingCourseCannotFallBackToBatchUpdate() {
        assertEquals(404, assertThrows(ApiException.class,
                () -> service.setSettings(8, 999L, form())).getStatus());
        assertTrue(changed.isEmpty());
        assertTrue(checked.isEmpty());
        assertFalse(committed);
        assertTrue(rolledBack);
    }

    @Test void explicitBatchStillUpdatesAllOwnedCourses() {
        service.setSettings(8, form());
        assertEquals(List.of(1L, 2L), changed);
        assertTrue(committed);
    }

    @Test void invalidLimitDoesNotPartiallyUpdate() {
        highest = new BigDecimal("101");
        assertThrows(ApiException.class, () -> service.setSettings(8, 2L, form()));
        assertTrue(changed.isEmpty());
        assertTrue(rolledBack);
    }
}
