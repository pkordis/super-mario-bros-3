package house.x1337.app.smb3.game.level.portal;

import house.x1337.app.smb3.enumeration.PortalType;
import house.x1337.app.smb3.model.game.portal.Portal;

import java.util.Objects;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.PortalType.IN;
import static house.x1337.app.smb3.enumeration.PortalType.OUT;

public interface PortalLinkRulesAware {
    default boolean isLinkable(final PortalType first, final PortalType second) {
        if (first == null || second == null) {
            return false;
        }
        return !(first == IN && second == IN) && !(first == OUT && second == OUT);
    }

    default Optional<Portal> destinationOf(final Portal entered, final Portal linked) {
        if (entered == null || linked == null || entered.getType() == null || linked.getType() == null) {
            return Optional.empty();
        }
        if (!entered.getType().isEnterable() || !linked.getType().isExitable()) {
            return Optional.empty();
        }
        if (!Objects.equals(linked.getLinksToId(), entered.getId())) {
            return Optional.empty();
        }
        return Optional.of(linked);
    }
}
