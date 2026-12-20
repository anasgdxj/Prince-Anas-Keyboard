#ifndef PRINCE_ANAS_LEGACY_HANDLE_REGISTRY_H
#define PRINCE_ANAS_LEGACY_HANDLE_REGISTRY_H

#include <cstdint>
#include <limits>
#include <memory>
#include <mutex>
#include <unordered_map>

namespace latinime {

typedef std::int32_t LegacyHandle;

// Keeps the legacy JNI jint API while preventing native pointers from being
// truncated to 32 bits on 64-bit Android. IDs are positive, monotonically
// allocated, never reused, and resolved under a mutex. Shared ownership keeps
// in-flight native calls alive while Java closes a handle.
template <typename T>
class LegacyHandleRegistry {
public:
    LegacyHandleRegistry() : next_handle_(1) {}

    LegacyHandle insert(const std::shared_ptr<T>& value) {
        if (!value) return 0;
        std::lock_guard<std::mutex> lock(mutex_);
        if (next_handle_ > static_cast<std::uint64_t>(
                (std::numeric_limits<LegacyHandle>::max)())) {
            return 0;
        }
        const LegacyHandle handle = static_cast<LegacyHandle>(next_handle_++);
        handles_.emplace(handle, value);
        return handle;
    }

    std::shared_ptr<T> get(LegacyHandle handle) const {
        if (handle <= 0) return std::shared_ptr<T>();
        std::lock_guard<std::mutex> lock(mutex_);
        typename std::unordered_map<LegacyHandle, std::shared_ptr<T> >::const_iterator it =
                handles_.find(handle);
        return it == handles_.end() ? std::shared_ptr<T>() : it->second;
    }

    std::shared_ptr<T> remove(LegacyHandle handle) {
        if (handle <= 0) return std::shared_ptr<T>();
        std::lock_guard<std::mutex> lock(mutex_);
        typename std::unordered_map<LegacyHandle, std::shared_ptr<T> >::iterator it =
                handles_.find(handle);
        if (it == handles_.end()) return std::shared_ptr<T>();
        std::shared_ptr<T> value = it->second;
        handles_.erase(it);
        return value;
    }

    std::size_t size() const {
        std::lock_guard<std::mutex> lock(mutex_);
        return handles_.size();
    }

private:
    mutable std::mutex mutex_;
    std::uint64_t next_handle_;
    std::unordered_map<LegacyHandle, std::shared_ptr<T> > handles_;
};

} // namespace latinime

#endif // PRINCE_ANAS_LEGACY_HANDLE_REGISTRY_H
