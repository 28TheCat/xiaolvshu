package com.xiaohongshu.auth;

import com.xiaohongshu.auth.config.SaTokenJwtConfig;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Opaque token Sa-Token configuration test.
 */
class SaTokenJwtConfigTest {
    @Test void createsDefaultOpaqueTokenLogic() {
        var config = new SaTokenJwtConfig();
        assertThat(config.stpLogic()).isNotNull();
    }
}
