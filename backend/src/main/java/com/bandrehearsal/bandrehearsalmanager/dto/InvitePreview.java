package com.bandrehearsal.bandrehearsalmanager.dto;

import java.util.List;

/**
 * What someone sees after opening an invite link.
 *
 * @param unclaimed members without an account, one of whom may be the person opening the link
 */
public record InvitePreview(Long groupId, String groupName, boolean alreadyMember, List<UnclaimedMember> unclaimed) {

    public record UnclaimedMember(Long id, String name, String instrument) {
    }
}
