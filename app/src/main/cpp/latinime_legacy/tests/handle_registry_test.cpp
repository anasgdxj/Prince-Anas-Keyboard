#include "../legacy_handle_registry.h"

#include <cassert>
#include <memory>
#include <mutex>
#include <set>
#include <thread>
#include <vector>

struct TestObject {
    explicit TestObject(int v) : value(v) {}
    int value;
};

int main() {
    latinime::LegacyHandleRegistry<TestObject> registry;
    std::shared_ptr<TestObject> original(new TestObject(41));
    const latinime::LegacyHandle handle = registry.insert(original);

    assert(handle > 0);
    assert(registry.get(handle) == original);
    std::shared_ptr<TestObject> in_flight = registry.get(handle);
    std::shared_ptr<TestObject> removed = registry.remove(handle);
    assert(removed == original);
    assert(!registry.get(handle));
    assert(in_flight->value == 41);
    assert(registry.size() == 0);

    const int thread_count = 8;
    const int ids_per_thread = 128;
    std::mutex ids_mutex;
    std::set<latinime::LegacyHandle> ids;
    std::vector<std::thread> threads;
    for (int t = 0; t < thread_count; ++t) {
        threads.push_back(std::thread([&registry, &ids_mutex, &ids]() {
            for (int i = 0; i < ids_per_thread; ++i) {
                std::shared_ptr<TestObject> object(new TestObject(i));
                latinime::LegacyHandle id = registry.insert(object);
                assert(id > 0);
                std::lock_guard<std::mutex> lock(ids_mutex);
                assert(ids.insert(id).second);
            }
        }));
    }
    for (std::size_t i = 0; i < threads.size(); ++i) threads[i].join();
    assert(ids.size() == static_cast<std::size_t>(thread_count * ids_per_thread));
    assert(registry.size() == ids.size());
    return 0;
}
