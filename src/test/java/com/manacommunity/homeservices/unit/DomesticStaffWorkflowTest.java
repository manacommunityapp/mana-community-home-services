package com.manacommunity.homeservices.unit;

import com.manacommunity.common.model.Community;
import com.manacommunity.homeservices.dto.DomesticStaffRequest;
import com.manacommunity.homeservices.dto.DomesticStaffResponse;
import com.manacommunity.homeservices.model.DomesticStaff;
import com.manacommunity.homeservices.repository.DomesticStaffRepository;
import com.manacommunity.homeservices.service.impl.DomesticStaffServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Domestic Staff & Household Operations Workflow Tests")
class DomesticStaffWorkflowTest {

    @Mock
    private DomesticStaffRepository staffRepository;

    @InjectMocks
    private DomesticStaffServiceImpl staffService;

    private DomesticStaff sampleStaff;
    private Community community;

    @BeforeEach
    void setUp() {
        community = new Community();
        community.setId(5L);

        sampleStaff = DomesticStaff.builder()
                .id(10L)
                .community(community)
                .name("Sunita Sharma")
                .phone("9876543210")
                .role(DomesticStaff.StaffRole.COOK)
                .status(DomesticStaff.StaffStatus.ACTIVE)
                .rating(4.8)
                .reviewCount(25)
                .build();
    }

    @Test
    @DisplayName("Get all staff by community and role")
    void testGetStaffByRole() {
        when(staffRepository.findByCommunityIdAndRoleOrderByNameAsc(5L, DomesticStaff.StaffRole.COOK))
                .thenReturn(List.of(sampleStaff));

        List<DomesticStaffResponse> result = staffService.getStaff(5L, DomesticStaff.StaffRole.COOK);
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Sunita Sharma", result.get(0).getName());
        assertEquals("COOK", result.get(0).getRole());
        verify(staffRepository).findByCommunityIdAndRoleOrderByNameAsc(5L, DomesticStaff.StaffRole.COOK);
    }

    @Test
    @DisplayName("Get staff by ID successfully")
    void testGetStaffById() {
        when(staffRepository.findById(10L)).thenReturn(Optional.of(sampleStaff));

        DomesticStaffResponse response = staffService.getStaffById(10L);
        assertNotNull(response);
        assertEquals(10L, response.getId());
        assertEquals("Sunita Sharma", response.getName());
        assertEquals(4.8, response.getRating());
        verify(staffRepository).findById(10L);
    }

    @Test
    @DisplayName("Create domestic staff registration")
    void testCreateStaff() {
        DomesticStaffRequest request = new DomesticStaffRequest();
        request.setName("Sunita Sharma");
        request.setPhone("9876543210");
        request.setRole(DomesticStaff.StaffRole.COOK);
        request.setMonthlySalary(BigDecimal.valueOf(3000));

        when(staffRepository.save(any(DomesticStaff.class))).thenReturn(sampleStaff);

        DomesticStaffResponse response = staffService.createStaff(5L, request);
        assertNotNull(response);
        assertEquals("Sunita Sharma", response.getName());
        verify(staffRepository).save(any(DomesticStaff.class));
    }

    @Test
    @DisplayName("Remove domestic staff")
    void testRemoveStaff() {
        when(staffRepository.findById(10L)).thenReturn(Optional.of(sampleStaff));
        doNothing().when(staffRepository).delete(sampleStaff);

        staffService.removeStaff(10L);
        verify(staffRepository).delete(sampleStaff);
    }
}
