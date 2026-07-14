package com.hd.lab.business;

import com.hd.lab.business.mapper.BusinessMapper;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessMapperExpirationContractTest {

    @Test
    void expirationFilterBelongsToReservationCalendarNotRoomStations() throws NoSuchMethodException {
        String stationSql = sqlFor("selectStationsByRoomId", Long.class);
        String calendarSql = sqlFor("selectRoomCalendar", Long.class);

        assertThat(stationSql).doesNotContain("end_time > NOW()");
        assertThat(calendarSql).contains("end_time > NOW()");
    }

    private String sqlFor(String methodName, Class<?>... parameterTypes) throws NoSuchMethodException {
        Select select = BusinessMapper.class.getMethod(methodName, parameterTypes).getAnnotation(Select.class);
        return String.join("\n", select.value());
    }
}
