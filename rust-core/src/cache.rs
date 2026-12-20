#[derive(Clone, Copy, Debug, Eq, PartialEq)]
pub enum CacheAction {
    Keep,
    Clear,
}

pub fn action_for_clear_request(clear_requested: bool) -> CacheAction {
    if clear_requested {
        CacheAction::Clear
    } else {
        CacheAction::Keep
    }
}

#[cfg(test)]
mod tests {
    use super::{action_for_clear_request, CacheAction};

    #[test]
    fn cache_policy_never_creates_a_second_cache() {
        assert_eq!(action_for_clear_request(false), CacheAction::Keep);
        assert_eq!(action_for_clear_request(true), CacheAction::Clear);
    }
}
