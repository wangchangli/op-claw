package ai.openclaw.opclaw.core.spi;

import ai.openclaw.opclaw.core.model.InboundMessage;
import ai.openclaw.opclaw.core.model.ReplyPayload;

public interface ChannelAdapter<I, O> {
    String channelId();

    InboundMessage toInboundMessage(I input);

    O fromReplyPayload(ReplyPayload payload);
}