pub fn tab_limit(memory_class_mb: i32, large_heap: bool) -> usize {
    let memory_class = memory_class_mb.max(0);
    let base = match memory_class {
        0..=96 => 8,
        97..=192 => 16,
        193..=384 => 24,
        _ => 32,
    };
    if large_heap {
        (base + 4).min(36)
    } else {
        base
    }
}

#[cfg(test)]
mod tests {
    use super::tab_limit;

    #[test]
    fn metadata_limit_scales_with_android_memory_class() {
        assert_eq!(tab_limit(64, false), 8);
        assert_eq!(tab_limit(128, false), 16);
        assert_eq!(tab_limit(256, false), 24);
        assert_eq!(tab_limit(512, false), 32);
    }

    #[test]
    fn large_heap_adjustment_is_capped() {
        assert_eq!(tab_limit(64, true), 12);
        assert_eq!(tab_limit(2048, true), 36);
    }
}
