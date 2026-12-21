pub const MAX_HISTORY_ENTRIES: usize = 100;
pub const MAX_TITLE_BYTES: usize = 256;

pub fn bounded_title(title: &str) -> String {
    let mut end = title.len().min(MAX_TITLE_BYTES);
    while !title.is_char_boundary(end) {
        end -= 1;
    }
    title[..end].to_owned()
}

#[cfg(test)]
mod tests {
    use super::{bounded_title, MAX_TITLE_BYTES};

    #[test]
    fn title_bound_preserves_utf8_boundaries() {
        let value = format!("{}🙂", "a".repeat(MAX_TITLE_BYTES - 1));
        let bounded = bounded_title(&value);
        assert!(bounded.len() <= MAX_TITLE_BYTES);
        assert!(bounded.is_char_boundary(bounded.len()));
    }
}
