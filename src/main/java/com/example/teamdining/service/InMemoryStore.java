package com.example.teamdining.service;

import com.example.teamdining.domain.merchant.model.Merchant;
import com.example.teamdining.domain.team.model.Team;
import com.example.teamdining.domain.user.model.UserFeature;
import com.example.teamdining.domain.user.model.VisitRecord;

import java.time.Instant;
import java.util.*;

/**
 * 默认的内存实现，既是示例数据，也是一个数据源插件实现。
 */
public class InMemoryStore implements MerchantDataSource, UserFeatureDataSource {
    private final Map<String, Team> teams = new HashMap<>();
    private final Map<String, UserFeature> userFeatures = new HashMap<>();
    private final Map<String, Merchant> merchants = new HashMap<>();

    public InMemoryStore() {
        seed();
    }

    public Team saveTeam(Team team) {
        teams.put(team.getId(), team);
        return team;
    }

    public Optional<Team> findTeam(String id) {
        return Optional.ofNullable(teams.get(id));
    }

    public Collection<Team> allTeams() {
        return teams.values();
    }

    @Override
    public List<UserFeature> getFeaturesForTeam(String teamId) {
        Team team = teams.get(teamId);
        if (team == null) {
            return Collections.emptyList();
        }
        List<UserFeature> result = new ArrayList<>();
        for (String uid : team.getMemberIds()) {
            UserFeature f = userFeatures.get(uid);
            if (f != null) {
                result.add(f);
            }
        }
        return result;
    }

    @Override
    public List<Merchant> listMerchants() {
        return new ArrayList<>(merchants.values());
    }

    @Override
    public List<Merchant> listMerchantsByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return listMerchants();
        }
        List<Merchant> result = new ArrayList<>();
        for (String id : ids) {
            Merchant m = merchants.get(id);
            if (m != null) {
                result.add(m);
            }
        }
        return result;
    }

    private void seed() {
        Team team = new Team("Friday Dinner", "u1");
        saveTeam(team);

        UserFeature u1 = new UserFeature();
        u1.setUserId("u1");
        u1.setCuisinePrefs(Arrays.asList("Sichuan", "BBQ"));
        u1.setTasteProfile("spicy");
        u1.setAvgSpend(120);
        u1.setLocation("downtown");
        u1.setHomeLat(31.2304);
        u1.setHomeLng(121.4737);
        u1.setRecentVisits(Collections.singletonList(new VisitRecord("m1", Instant.now().minusSeconds(86400 * 3))));
        userFeatures.put("u1", u1);

        UserFeature u2 = new UserFeature();
        u2.setUserId("u2");
        u2.setCuisinePrefs(Arrays.asList("Cantonese", "Hotpot"));
        u2.setTasteProfile("mild");
        u2.setAvgSpend(150);
        u2.setLocation("midtown");
        u2.setHomeLat(31.2200);
        u2.setHomeLng(121.4800);
        u2.setRecentVisits(Collections.singletonList(new VisitRecord("m2", Instant.now().minusSeconds(86400 * 2))));
        userFeatures.put("u2", u2);

        team.getMemberIds().add("u2");

        Merchant m1 = new Merchant();
        m1.setId("m1");
        m1.setName("Red Chili Hotpot");
        m1.setCuisineTags(Arrays.asList("Sichuan", "Hotpot"));
        m1.setPriceAvg(130);
        m1.setLocation("downtown");
        m1.setLat(31.2280);
        m1.setLng(121.4700);
        m1.setTasteRating(4.6);
        m1.setServiceRating(4.3);
        m1.setHasPrivateRoom(true);
        m1.setOpenHours("10:00-22:30");
        merchants.put(m1.getId(), m1);

        Merchant m2 = new Merchant();
        m2.setId("m2");
        m2.setName("Canton Delight");
        m2.setCuisineTags(Collections.singletonList("Cantonese"));
        m2.setPriceAvg(160);
        m2.setLocation("midtown");
        m2.setLat(31.2150);
        m2.setLng(121.4850);
        m2.setTasteRating(4.5);
        m2.setServiceRating(4.4);
        m2.setHasPrivateRoom(false);
        m2.setOpenHours("11:00-21:30");
        merchants.put(m2.getId(), m2);
    }
}

