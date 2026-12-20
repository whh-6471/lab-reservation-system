package com.campus.lab.service;

import com.campus.lab.common.BizException;
import com.campus.lab.common.LoginUser;
import com.campus.lab.common.ReservationStatus;
import com.campus.lab.common.Role;
import com.campus.lab.entity.Reservation;
import com.campus.lab.repository.AuditRecordRepository;
import com.campus.lab.repository.LabRepository;
import com.campus.lab.repository.ReservationRepository;
import com.campus.lab.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private LabRepository labRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditRecordRepository auditRecordRepository;

    @Mock
    private SystemConfigService systemConfigService;

    @Mock
    private AuditLogService auditLogService;

    private ReservationService reservationService;

    @BeforeEach
    void setUp() {
        reservationService = new ReservationService(reservationRepository, labRepository, userRepository,
                auditRecordRepository, systemConfigService, auditLogService);
    }

    @Test
    void cancel_deniesOtherApplicantWith403And1003() {
        Reservation reservation = reservation(2L);
        when(reservationRepository.findById(10L)).thenReturn(Optional.of(reservation));
        LoginUser currentUser = loginUser(3L, Role.STUDENT);

        assertThatThrownBy(() -> reservationService.cancel(10L, currentUser, null))
                .isInstanceOfSatisfying(BizException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(403);
                    assertThat(e.getCode()).isEqualTo(1003);
                });

        verify(reservationRepository, never()).save(reservation);
    }

    @Test
    void getVisible_deniesOtherStudentWith403And1003() {
        Reservation reservation = reservation(2L);
        when(reservationRepository.findById(10L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.getVisible(10L, loginUser(3L, Role.STUDENT)))
                .isInstanceOfSatisfying(BizException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(403);
                    assertThat(e.getCode()).isEqualTo(1003);
                });
    }

    @Test
    void getVisible_allowsTeacherToViewAnyReservation() {
        Reservation reservation = reservation(2L);
        when(reservationRepository.findById(10L)).thenReturn(Optional.of(reservation));

        reservationService.getVisible(10L, loginUser(3L, Role.TEACHER));
    }

    private Reservation reservation(Long applicantId) {
        Reservation reservation = new Reservation();
        reservation.setId(10L);
        reservation.setApplicantId(applicantId);
        reservation.setStatus(ReservationStatus.PENDING);
        reservation.setReservationDate(LocalDate.now().plusDays(1));
        reservation.setStartTime(LocalTime.of(10, 0));
        return reservation;
    }

    private LoginUser loginUser(Long id, String role) {
        LoginUser user = new LoginUser();
        user.setId(id);
        user.setRole(role);
        return user;
    }
}
