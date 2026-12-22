package com.manacommunity.homeservices;

import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.model.Community;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.homeservices.controller.HomeServiceMarketplaceController;
import com.manacommunity.homeservices.controller.PetController;
import com.manacommunity.homeservices.dto.PetDto;
import com.manacommunity.homeservices.entity.HomeServiceMarketplaceBooking;
import com.manacommunity.homeservices.entity.HomeServiceMarketplaceProvider;
import com.manacommunity.homeservices.service.HomeServiceMarketplaceService;
import com.manacommunity.homeservices.service.LoggedInUserService;
import com.manacommunity.homeservices.service.PetRegistryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HomeServicesTenantIsolationTest {

    @Mock HomeServiceMarketplaceService marketplaceService;
    @Mock LoggedInUserService loggedInUserService;
    @Mock PetRegistryService petRegistryService;

    private UserPrincipal principal(long userId, long communityId, String role) {
        Community c = Community.builder().id(communityId).name("C" + communityId).type("APARTMENT").active(true).build();
        AppUser u = AppUser.builder().id(userId).email("hs" + userId + "@mana.test").role(role).community(c).build();
        return new UserPrincipal(userId, u.getEmail(), "pw",
                List.of(new SimpleGrantedAuthority("ROLE_" + role)), u);
    }

    @Test
    void marketplaceBookingsAndPetEndpointsEnforceCommunityAndOwnerIsolation() {
        UserPrincipal residentC1 = principal(10L, 1L, "MEMBER");
        UserPrincipal neighborC1 = principal(11L, 1L, "MEMBER");
        when(loggedInUserService.resolve(residentC1)).thenReturn(residentC1.getAppUser());
        when(loggedInUserService.resolve(neighborC1)).thenReturn(neighborC1.getAppUser());

        when(marketplaceService.getProviderById(5L))
                .thenReturn(HomeServiceMarketplaceProvider.builder().id(5L).communityId(2L).build());
        when(marketplaceService.getBookingById(50L))
                .thenReturn(HomeServiceMarketplaceBooking.builder().id(50L).communityId(1L).residentUserId(10L).build());
        when(marketplaceService.getBookingById(51L))
                .thenReturn(HomeServiceMarketplaceBooking.builder().id(51L).communityId(2L).residentUserId(20L).build());

        HomeServiceMarketplaceController mpCtrl = new HomeServiceMarketplaceController(marketplaceService, loggedInUserService);
        assertThatThrownBy(() -> mpCtrl.getProvider(5L, residentC1))
                .isInstanceOf(UnauthorizedActionException.class);
        assertThatThrownBy(() -> mpCtrl.getAllBookings(2L, null, residentC1))
                .isInstanceOf(UnauthorizedActionException.class);
        assertThatThrownBy(() -> mpCtrl.cancelBooking(51L, Map.of("reason", "x"), residentC1))
                .isInstanceOf(UnauthorizedActionException.class);
        assertThatThrownBy(() -> mpCtrl.cancelBooking(50L, Map.of("reason", "x"), neighborC1))
                .isInstanceOf(UnauthorizedActionException.class);

        when(petRegistryService.getPetById(99L))
                .thenReturn(PetDto.builder().id(99L).communityId(2L).build());
        PetController petCtrl = new PetController(petRegistryService);
        assertThatThrownBy(() -> petCtrl.getPetById(99L, residentC1))
                .isInstanceOf(UnauthorizedActionException.class);
        assertThatThrownBy(() -> petCtrl.getPets(2L, null, null, residentC1))
                .isInstanceOf(UnauthorizedActionException.class);
    }
}
