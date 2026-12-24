#pragma once
// Stand-in for the Windows <ppltasks.h>, only enough for UnitConverter.cpp to compile on Linux.
// UnitConverter.cpp uses concurrency::task for currency refresh only; the oracle never passes a currency
// data loader, so none of this runs. See tools/oracle/README.md.
#include <utility>

namespace concurrency
{
    template <typename T>
    class task
    {
    public:
        task() : m_value() {}
        explicit task(T value) : m_value(std::move(value)) {}
        template <typename F>
        auto then(F f) const -> task<decltype(f(std::declval<T>()))>
        {
            return task<decltype(f(std::declval<T>()))>(f(m_value));
        }
        T get() const { return m_value; }
    private:
        T m_value;
    };

    template <typename T>
    task<T> task_from_result(T value)
    {
        return task<T>(std::move(value));
    }
}
