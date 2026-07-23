package com.example.habbit

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager2.widget.ViewPager2
import com.example.habbit.databinding.ActivityOnboardingBinding
import com.example.habbit.ui.onboarding.OnboardingAdapter
import com.example.habbit.ui.onboarding.OnboardingFragment1
import com.example.habbit.ui.onboarding.OnboardingFragment2
import com.example.habbit.ui.onboarding.OnboardingFragment3

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private lateinit var preferences: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = getSharedPreferences(ONBOARDING_PREFS, MODE_PRIVATE)

        if (preferences.getBoolean(KEY_COMPLETED, false)) {
            openMainActivity()
            return
        }

        enableEdgeToEdge()
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyWindowInsets()
        setupPager()
        setupIndicators()
        setupButtons()
    }

    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    private fun setupPager() {
        binding.viewPager.adapter = OnboardingAdapter(
            this,
            listOf(
                OnboardingFragment1(),
                OnboardingFragment2(),
                OnboardingFragment3()
            )
        )
        binding.viewPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    updateIndicators(position)
                    updateButtons(position)
                }
            }
        )
    }

    private fun setupIndicators() {
        repeat(PAGE_COUNT) {
            binding.indicatorContainer.addView(createIndicator(active = false))
        }
        updateIndicators(0)
    }

    private fun createIndicator(active: Boolean): View {
        val density = resources.displayMetrics.density
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ((if (active) 26 else 8) * density).toInt(),
                (8 * density).toInt()
            ).apply {
                marginEnd = (7 * density).toInt()
            }
            setBackgroundResource(
                if (active) R.drawable.bg_onboarding_indicator_active
                else R.drawable.bg_onboarding_indicator_inactive
            )
        }
    }

    private fun updateIndicators(selectedPosition: Int) {
        val density = resources.displayMetrics.density
        for (index in 0 until binding.indicatorContainer.childCount) {
            val active = index == selectedPosition
            binding.indicatorContainer.getChildAt(index).apply {
                layoutParams = (layoutParams as LinearLayout.LayoutParams).apply {
                    width = ((if (active) 26 else 8) * density).toInt()
                    height = (8 * density).toInt()
                }
                setBackgroundResource(
                    if (active) R.drawable.bg_onboarding_indicator_active
                    else R.drawable.bg_onboarding_indicator_inactive
                )
            }
        }
    }

    private fun setupButtons() {
        binding.btnSkip.setOnClickListener { completeOnboarding() }
        binding.btnNext.setOnClickListener {
            binding.viewPager.currentItem = (binding.viewPager.currentItem + 1)
                .coerceAtMost(PAGE_COUNT - 1)
        }
        binding.btnGetStarted.setOnClickListener { completeOnboarding() }
        updateButtons(0)
    }

    private fun updateButtons(position: Int) {
        val isLastPage = position == PAGE_COUNT - 1
        binding.btnSkip.visibility = if (isLastPage) View.GONE else View.VISIBLE
        binding.btnNext.visibility = if (isLastPage) View.GONE else View.VISIBLE
        binding.btnGetStarted.visibility = if (isLastPage) View.VISIBLE else View.GONE
    }

    private fun completeOnboarding() {
        preferences.edit().putBoolean(KEY_COMPLETED, true).apply()
        openMainActivity()
    }

    private fun openMainActivity() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    companion object {
        private const val PAGE_COUNT = 3
        private const val ONBOARDING_PREFS = "onboarding_prefs"
        private const val KEY_COMPLETED = "onboarding_completed"
    }
}
