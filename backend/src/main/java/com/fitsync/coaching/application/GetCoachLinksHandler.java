package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.UserDirectory;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Each side's links: the coach's clients and invitations, the client's coach and invitations. */
public final class GetCoachLinksHandler {

    private final CoachClientRepository links;
    private final UserDirectory users;

    public GetCoachLinksHandler(CoachClientRepository links, UserDirectory users) {
        this.links = links;
        this.users = users;
    }

    public List<CoachLinkView> forCoach(UUID coachId) {
        return views(links.findByCoach(new CoachId(coachId)));
    }

    public List<CoachLinkView> forClient(UUID clientId) {
        return views(links.findByClient(new ClientId(clientId)));
    }

    /** One call to Identity for all the emails of the list. */
    private List<CoachLinkView> views(List<CoachClient> found) {
        Set<UUID> people = new HashSet<>();
        found.forEach(link -> {
            people.add(link.coachId().value());
            people.add(link.clientId().value());
        });
        var emails = people.isEmpty() ? Map.<UUID, String>of() : users.emailsOf(people);
        return found.stream().map(link -> CoachLinkView.of(link, emails)).toList();
    }
}
