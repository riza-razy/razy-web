pub mod cache;
pub mod history;
mod manager;

use std::ffi::c_void;

#[no_mangle]
pub extern "system" fn Java_com_razy_browser_RustCore_nativeTabLimit(
    _environment: *mut c_void,
    _class: *mut c_void,
    memory_class_mb: i32,
    large_heap: u8,
) -> i32 {
    manager::tab_limit(memory_class_mb, large_heap != 0) as i32
}

#[no_mangle]
pub extern "system" fn Java_com_razy_browser_RustCore_nativeHistoryTitleLimit(
    _environment: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    history::MAX_TITLE_BYTES as i32
}

#[no_mangle]
pub extern "system" fn Java_com_razy_browser_RustCore_nativeHistoryEntryLimit(
    _environment: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    history::MAX_HISTORY_ENTRIES as i32
}

#[no_mangle]
pub extern "system" fn Java_com_razy_browser_RustCore_nativeShouldClearCache(
    _environment: *mut c_void,
    _class: *mut c_void,
    requested: u8,
) -> u8 {
    u8::from(cache::action_for_clear_request(requested != 0) == cache::CacheAction::Clear)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn jni_tab_limit_uses_bounded_policy() {
        assert_eq!(
            Java_com_razy_browser_RustCore_nativeTabLimit(
                std::ptr::null_mut(),
                std::ptr::null_mut(),
                64,
                0,
            ),
            8
        );
        assert_eq!(
            Java_com_razy_browser_RustCore_nativeTabLimit(
                std::ptr::null_mut(),
                std::ptr::null_mut(),
                256,
                0,
            ),
            24
        );
    }
}
