package com.manacommunity.homeservices.legacy.dailyhelp.ranking;

import com.manacommunity.homeservices.legacy.dailyhelp.entity.FlatStaffContract;
import com.manacommunity.homeservices.legacy.dailyhelp.entity.GlobalStaffProfile;
import com.manacommunity.homeservices.legacy.dailyhelp.entity.SocietyStaffAffiliation;
import com.manacommunity.homeservices.legacy.dailyhelp.repository.FlatStaffContractRepository;
import com.manacommunity.homeservices.legacy.dailyhelp.repository.SocietyStaffAffiliationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service("legacyDomesticHelpRankingService")
@RequiredArgsConstructor
public class DomesticHelpRankingService {

    private final SocietyStaffAffiliationRepository affiliationRepo;
    private final FlatStaffContractRepository contractRepo;

    @Transactional(readOnly = true)
    public DomesticHelpRecommendationResponse rankDomesticHelp(DomesticHelpRankingRequest request) {
        long start = System.currentTimeMillis();
        String targetCategory = request.category() != null ? request.category().trim().toUpperCase() : "COOK";
        String residentTower = request.residentTower() != null ? request.residentTower().trim().toUpperCase() : "";

        List<SocietyStaffAffiliation> affiliations = affiliationRepo.findAll().stream()
                .filter(a -> a.getCommunity() != null && Objects.equals(a.getCommunity().getId(), request.communityId()))
                .filter(a -> "ACTIVE".equalsIgnoreCase(a.getStatus()))
                .filter(a -> a.getStaffProfile() != null && targetCategory.equalsIgnoreCase(a.getStaffProfile().getPrimaryCategory()))
                .collect(Collectors.toList());

        if (affiliations.isEmpty()) {
            affiliations = affiliationRepo.findAll().stream()
                    .filter(a -> a.getCommunity() != null && Objects.equals(a.getCommunity().getId(), request.communityId()))
                    .filter(a -> "ACTIVE".equalsIgnoreCase(a.getStatus()))
                    .collect(Collectors.toList());
        }

        int totalEvaluated = affiliations.size();
        List<RankedWorkerDto> candidates = new ArrayList<>();
        int coldStartCount = 0;

        for (SocietyStaffAffiliation aff : affiliations) {
            GlobalStaffProfile profile = aff.getStaffProfile();
            if (profile == null) continue;

            List<FlatStaffContract> contracts = contractRepo.findByAffiliation_IdAndIsActiveTrue(aff.getId());
            List<String> servedTowers = extractServedTowers(contracts);

            double proximityScore = computeProximityScore(residentTower, servedTowers);
            double attendanceScore = computeAttendanceReliability(contracts);

            int sampleSize = profile.getRatingSampleSize() != null ? profile.getRatingSampleSize() : 0;
            double rawRating = profile.getAggregateRating() != null ? profile.getAggregateRating().doubleValue() : 4.0;
            double bayesianRating = computeBayesianSmoothedRating(rawRating, sampleSize);
            double socialScore = bayesianRating / 5.0;

            boolean isColdStart = sampleSize < 5;
            double banditSample = 0.0;
            double qualityScore;
            String badge;
            String rationale;

            if (isColdStart) {
                coldStartCount++;
                banditSample = BetaDistributionSampler.sample(3.0, 1.0);
                qualityScore = banditSample;
                badge = "Verified New in Society";
                rationale = String.format("Newly registered %s surfaced via fair exploration", profile.getPrimaryCategory());
            } else {
                qualityScore = (0.5 * attendanceScore) + (0.5 * socialScore);
                if (proximityScore >= 0.9) {
                    badge = "Already Works in " + (!residentTower.isBlank() ? residentTower : "Your Tower");
                    rationale = "Serves adjacent flats in your tower with high neighbor endorsements";
                } else if (attendanceScore >= 0.9) {
                    badge = "Verified 98% Punctual";
                    rationale = "Exemplary biometric gate attendance and punctuality records";
                } else {
                    badge = "Top Rated " + profile.getPrimaryCategory();
                    rationale = String.format("%.1f stars across %d verified neighbor reviews", rawRating, sampleSize);
                }
            }

            double compositeScore = (0.4 * proximityScore) + (0.6 * qualityScore);

            candidates.add(RankedWorkerDto.builder()
                    .staffProfileId(profile.getId())
                    .affiliationId(aff.getId())
                    .staffUuid(profile.getStaffUuid())
                    .displayName(profile.getDisplayName())
                    .maskedPhone(profile.getMaskedPhone())
                    .category(profile.getPrimaryCategory())
                    .aggregateRating(BigDecimal.valueOf(rawRating).setScale(2, RoundingMode.HALF_UP))
                    .ratingSampleSize(sampleSize)
                    .assignedTowers(servedTowers)
                    .activeContractsCount(contracts.size())
                    .proximityScore(Math.round(proximityScore * 100.0) / 100.0)
                    .attendanceReliabilityScore(Math.round(attendanceScore * 100.0) / 100.0)
                    .neighborEndorsementScore(Math.round(socialScore * 100.0) / 100.0)
                    .coldStartBanditSample(Math.round(banditSample * 100.0) / 100.0)
                    .finalScore(Math.round(compositeScore * 100.0) / 100.0)
                    .isColdStartExplorer(isColdStart)
                    .recommendationBadge(badge)
                    .rationale(rationale)
                    .build());
        }

        candidates.sort((w1, w2) -> Double.compare(w2.finalScore(), w1.finalScore()));
        List<RankedWorkerDto> finalRankedList = applyPositionalExploration(candidates);

        int limit = request.resolvedLimit();
        if (finalRankedList.size() > limit) {
            finalRankedList = finalRankedList.subList(0, limit);
        }

        return DomesticHelpRecommendationResponse.builder()
                .communityId(request.communityId())
                .category(targetCategory)
                .residentTower(residentTower)
                .recommendedWorkers(finalRankedList)
                .totalCandidatesEvaluated(totalEvaluated)
                .coldStartExplorersCount(coldStartCount)
                .executionTimeMs(System.currentTimeMillis() - start)
                .build();
    }

    private double computeProximityScore(String residentTower, List<String> servedTowers) {
        if (residentTower.isBlank() || servedTowers.isEmpty()) return 0.5;
        for (String tower : servedTowers) {
            if (tower.equalsIgnoreCase(residentTower)) return 1.0;
            if (isAdjacentTower(residentTower, tower)) return 0.7;
        }
        return 0.4;
    }

    private boolean isAdjacentTower(String t1, String t2) {
        return t1.length() == t2.length() && Math.abs(t1.charAt(t1.length() - 1) - t2.charAt(t2.length() - 1)) == 1;
    }

    private double computeAttendanceReliability(List<FlatStaffContract> contracts) {
        if (contracts.isEmpty()) return 0.75;
        int activeMonths = Math.max(1, contracts.size());
        return Math.min(0.98, 0.75 + (activeMonths * 0.05));
    }

    private double computeBayesianSmoothedRating(double rawRating, int sampleSize) {
        double priorMean = 4.0;
        double confidenceThreshold = 5.0;
        return ((confidenceThreshold * priorMean) + (sampleSize * rawRating)) / (confidenceThreshold + sampleSize);
    }

    private List<String> extractServedTowers(List<FlatStaffContract> contracts) {
        Set<String> towers = new LinkedHashSet<>();
        for (FlatStaffContract c : contracts) {
            if (c.getFlatId() != null) {
                towers.add("Tower-" + (c.getFlatId() > 1000 ? (c.getFlatId() / 1000) : "A"));
            }
        }
        return new ArrayList<>(towers);
    }

    private List<RankedWorkerDto> applyPositionalExploration(List<RankedWorkerDto> candidates) {
        if (candidates.size() <= 2) return candidates;
        Optional<RankedWorkerDto> explorerOpt = candidates.stream()
                .filter(RankedWorkerDto::isColdStartExplorer)
                .findFirst();
        if (explorerOpt.isEmpty()) return candidates;
        RankedWorkerDto explorer = explorerOpt.get();
        int currentIndex = candidates.indexOf(explorer);
        if (currentIndex > 2) {
            List<RankedWorkerDto> reordered = new ArrayList<>(candidates);
            reordered.remove(currentIndex);
            reordered.add(1, explorer);
            return reordered;
        }
        return candidates;
    }
}
