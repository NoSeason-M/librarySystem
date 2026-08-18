// 交互动画角色引擎 —— 从 careercompass 登录页（login-animated-characters）原生 JS 移植。
// 行为与原版一致：鼠标跟随、随机眨眼、邮箱聚焦对视、密码聚焦转头回避、
// 显示密码偷看、登录失败沮丧摇头。
//
// 用法：在登录/注册页 onMounted 时传入整个 auth 页面容器 root，
// 模块在 root 内按 data-char-* 属性 / id 查找角色场景与表单输入，启动动画。
// 登录失败时调用返回对象的 triggerLoginError() 触发摇头动画；页面卸载时 destroy()。
export interface AnimatedCharacters {
  /** 登录/注册失败时调用：角色沮丧表情 + 摇头（2.5s 后自动恢复） */
  triggerLoginError(): void
  /** 移除所有事件监听与定时器 */
  destroy(): void
}

export function initAnimatedCharacters(root: HTMLElement): AnimatedCharacters | null {
  const q = <T extends HTMLElement = HTMLElement>(sel: string): T | null => root.querySelector<T>(sel)

  // 表单元素（父页面通过 data-char-* 标记）
  // 注意：下方 if 守卫保证这些元素必然存在（缺失时整个引擎返回 null）。
  // 闭包内 TS 无法保留 null 收窄，故声明处用 `!` 断言为非空。
  const emailInput = q<HTMLInputElement>('[data-char-email]')!
  const passwordInput = q<HTMLInputElement>('[data-char-password]')!
  const toggleBtn = q<HTMLButtonElement>('[data-char-toggle]')!
  const eyeIcon = q('[data-char-eye]')!
  const eyeOffIcon = q('[data-char-eye-off]')!

  // 角色与面部元素
  const purple = q('#char-purple')!
  const black = q('#char-black')!
  const orange = q('#char-orange')!
  const yellow = q('#char-yellow')!

  const purpleEyes = q('#purple-eyes')!
  const purpleEyeL = q('#purple-eye-l')!
  const purpleEyeR = q('#purple-eye-r')!
  const purplePupilL = q('#purple-pupil-l')!
  const purplePupilR = q('#purple-pupil-r')!

  const blackEyes = q('#black-eyes')!
  const blackEyeL = q('#black-eye-l')!
  const blackEyeR = q('#black-eye-r')!
  const blackPupilL = q('#black-pupil-l')!
  const blackPupilR = q('#black-pupil-r')!

  const orangeEyes = q('#orange-eyes')!
  const orangePupilL = q('#orange-pupil-l')!
  const orangePupilR = q('#orange-pupil-r')!
  const orangeMouth = q('#orange-mouth')!

  const yellowEyes = q('#yellow-eyes')!
  const yellowPupilL = q('#yellow-pupil-l')!
  const yellowPupilR = q('#yellow-pupil-r')!
  const yellowMouth = q('#yellow-mouth')!

  if (
    !emailInput || !passwordInput || !toggleBtn || !eyeIcon || !eyeOffIcon ||
    !purple || !black || !orange || !yellow ||
    !purpleEyes || !purpleEyeL || !purpleEyeR || !purplePupilL || !purplePupilR ||
    !blackEyes || !blackEyeL || !blackEyeR || !blackPupilL || !blackPupilR ||
    !orangeEyes || !orangePupilL || !orangePupilR || !orangeMouth ||
    !yellowEyes || !yellowPupilL || !yellowPupilR || !yellowMouth
  ) {
    return null
  }

  // ---- 状态 ----
  let mouseX = 0
  let mouseY = 0
  let isTyping = false
  let isLookingAtEachOther = false
  let isPurpleBlinking = false
  let isBlackBlinking = false
  let isPurplePeeking = false
  let isPasswordFocused = false
  let showPassword = false
  let isLoginError = false
  let typingTimer: ReturnType<typeof setTimeout> | null = null
  let errorRecoverTimer: ReturnType<typeof setTimeout> | null = null

  const timers: ReturnType<typeof setTimeout>[] = []
  function later(fn: () => void, ms: number): ReturnType<typeof setTimeout> {
    const t = setTimeout(fn, ms)
    timers.push(t)
    return t
  }

  // ---- 位置计算 ----
  function calcPosition(el: HTMLElement) {
    const rect = el.getBoundingClientRect()
    const cx = rect.left + rect.width / 2
    const cy = rect.top + rect.height / 3
    const dx = mouseX - cx
    const dy = mouseY - cy
    const faceX = Math.max(-15, Math.min(15, dx / 20))
    const faceY = Math.max(-10, Math.min(10, dy / 30))
    const bodySkew = Math.max(-6, Math.min(6, -dx / 120))
    return { faceX, faceY, bodySkew }
  }

  function calcPupilOffset(el: HTMLElement, maxDist: number) {
    const rect = el.getBoundingClientRect()
    const cx = rect.left + rect.width / 2
    const cy = rect.top + rect.height / 2
    const dx = mouseX - cx
    const dy = mouseY - cy
    const dist = Math.min(Math.sqrt(dx * dx + dy * dy), maxDist)
    const angle = Math.atan2(dy, dx)
    return { x: Math.cos(angle) * dist, y: Math.sin(angle) * dist }
  }

  // ---- 主更新（对应原版 updateCharacters）----
  function updateCharacters() {
    const purplePos = calcPosition(purple)
    const blackPos = calcPosition(black)
    const orangePos = calcPosition(orange)
    const yellowPos = calcPosition(yellow)

    const pwdLen = passwordInput.value.length
    const isShowingPwd = pwdLen > 0 && showPassword
    const isLookingAway = isPasswordFocused && !showPassword

    // Purple body
    if (isShowingPwd) {
      purple.style.transform = 'skewX(0deg)'
      purple.style.height = '370px'
    } else if (isLookingAway) {
      purple.style.transform = 'skewX(-14deg) translateX(-20px)'
      purple.style.height = '410px'
    } else if (isTyping) {
      purple.style.transform = `skewX(${(purplePos.bodySkew || 0) - 12}deg) translateX(40px)`
      purple.style.height = '410px'
    } else {
      purple.style.transform = `skewX(${purplePos.bodySkew}deg)`
      purple.style.height = '370px'
    }

    // Purple eyes
    purpleEyeL.style.height = isPurpleBlinking ? '2px' : '18px'
    purpleEyeR.style.height = isPurpleBlinking ? '2px' : '18px'

    if (isLoginError) {
      purpleEyes.style.left = '30px'
      purpleEyes.style.top = '55px'
      purplePupilL.style.transform = 'translate(-3px, 4px)'
      purplePupilR.style.transform = 'translate(-3px, 4px)'
    } else if (isLookingAway) {
      purpleEyes.style.left = '20px'
      purpleEyes.style.top = '25px'
      purplePupilL.style.transform = 'translate(-5px, -5px)'
      purplePupilR.style.transform = 'translate(-5px, -5px)'
    } else if (isShowingPwd) {
      purpleEyes.style.left = '20px'
      purpleEyes.style.top = '35px'
      const px = isPurplePeeking ? 4 : -4
      const py = isPurplePeeking ? 5 : -4
      purplePupilL.style.transform = `translate(${px}px, ${py}px)`
      purplePupilR.style.transform = `translate(${px}px, ${py}px)`
    } else if (isLookingAtEachOther) {
      purpleEyes.style.left = '55px'
      purpleEyes.style.top = '65px'
      purplePupilL.style.transform = 'translate(3px, 4px)'
      purplePupilR.style.transform = 'translate(3px, 4px)'
    } else {
      purpleEyes.style.left = (45 + purplePos.faceX) + 'px'
      purpleEyes.style.top = (40 + purplePos.faceY) + 'px'
      const po = calcPupilOffset(purpleEyeL, 5)
      purplePupilL.style.transform = `translate(${po.x}px, ${po.y}px)`
      purplePupilR.style.transform = `translate(${po.x}px, ${po.y}px)`
    }

    // Black body
    if (isShowingPwd) {
      black.style.transform = 'skewX(0deg)'
    } else if (isLookingAway) {
      black.style.transform = 'skewX(12deg) translateX(-10px)'
    } else if (isLookingAtEachOther) {
      black.style.transform = `skewX(${(blackPos.bodySkew || 0) * 1.5 + 10}deg) translateX(20px)`
    } else if (isTyping) {
      black.style.transform = `skewX(${(blackPos.bodySkew || 0) * 1.5}deg)`
    } else {
      black.style.transform = `skewX(${blackPos.bodySkew}deg)`
    }

    // Black eyes
    blackEyeL.style.height = isBlackBlinking ? '2px' : '16px'
    blackEyeR.style.height = isBlackBlinking ? '2px' : '16px'

    if (isLoginError) {
      blackEyes.style.left = '15px'
      blackEyes.style.top = '40px'
      blackPupilL.style.transform = 'translate(-3px, 4px)'
      blackPupilR.style.transform = 'translate(-3px, 4px)'
    } else if (isLookingAway) {
      blackEyes.style.left = '10px'
      blackEyes.style.top = '20px'
      blackPupilL.style.transform = 'translate(-4px, -5px)'
      blackPupilR.style.transform = 'translate(-4px, -5px)'
    } else if (isShowingPwd) {
      blackEyes.style.left = '10px'
      blackEyes.style.top = '28px'
      blackPupilL.style.transform = 'translate(-4px, -4px)'
      blackPupilR.style.transform = 'translate(-4px, -4px)'
    } else if (isLookingAtEachOther) {
      blackEyes.style.left = '32px'
      blackEyes.style.top = '12px'
      blackPupilL.style.transform = 'translate(0px, -4px)'
      blackPupilR.style.transform = 'translate(0px, -4px)'
    } else {
      blackEyes.style.left = (26 + blackPos.faceX) + 'px'
      blackEyes.style.top = (32 + blackPos.faceY) + 'px'
      const bo = calcPupilOffset(blackEyeL, 4)
      blackPupilL.style.transform = `translate(${bo.x}px, ${bo.y}px)`
      blackPupilR.style.transform = `translate(${bo.x}px, ${bo.y}px)`
    }

    // Orange body
    if (isLoginError) {
      orangeMouth.style.left = (80 + orangePos.faceX) + 'px'
      orangeMouth.style.top = '130px'
    }
    if (isShowingPwd) {
      orange.style.transform = 'skewX(0deg)'
    } else {
      orange.style.transform = `skewX(${orangePos.bodySkew}deg)`
    }

    // Orange eyes
    if (isLoginError) {
      orangeEyes.style.left = '60px'
      orangeEyes.style.top = '95px'
      orangePupilL.style.transform = 'translate(-3px, 4px)'
      orangePupilR.style.transform = 'translate(-3px, 4px)'
    } else if (isLookingAway) {
      orangeEyes.style.left = '50px'
      orangeEyes.style.top = '75px'
      orangePupilL.style.transform = 'translate(-5px, -5px)'
      orangePupilR.style.transform = 'translate(-5px, -5px)'
    } else if (isShowingPwd) {
      orangeEyes.style.left = '50px'
      orangeEyes.style.top = '85px'
      orangePupilL.style.transform = 'translate(-5px, -4px)'
      orangePupilR.style.transform = 'translate(-5px, -4px)'
    } else {
      orangeEyes.style.left = (82 + orangePos.faceX) + 'px'
      orangeEyes.style.top = (90 + orangePos.faceY) + 'px'
      const oo = calcPupilOffset(orangePupilL, 5)
      orangePupilL.style.transform = `translate(${oo.x}px, ${oo.y}px)`
      orangePupilR.style.transform = `translate(${oo.x}px, ${oo.y}px)`
    }

    // Yellow body
    if (isShowingPwd) {
      yellow.style.transform = 'skewX(0deg)'
    } else {
      yellow.style.transform = `skewX(${yellowPos.bodySkew}deg)`
    }

    // Yellow eyes & mouth
    if (isLoginError) {
      yellowEyes.style.left = '35px'
      yellowEyes.style.top = '45px'
      yellowPupilL.style.transform = 'translate(-3px, 4px)'
      yellowPupilR.style.transform = 'translate(-3px, 4px)'
      yellowMouth.style.left = '30px'
      yellowMouth.style.top = '92px'
      yellowMouth.style.transform = 'rotate(-8deg)'
    } else if (isLookingAway) {
      yellowEyes.style.left = '20px'
      yellowEyes.style.top = '30px'
      yellowPupilL.style.transform = 'translate(-5px, -5px)'
      yellowPupilR.style.transform = 'translate(-5px, -5px)'
      yellowMouth.style.left = '15px'
      yellowMouth.style.top = '78px'
      yellowMouth.style.transform = 'rotate(0deg)'
    } else if (isShowingPwd) {
      yellowEyes.style.left = '20px'
      yellowEyes.style.top = '35px'
      yellowPupilL.style.transform = 'translate(-5px, -4px)'
      yellowPupilR.style.transform = 'translate(-5px, -4px)'
      yellowMouth.style.left = '10px'
      yellowMouth.style.top = '88px'
      yellowMouth.style.transform = 'rotate(0deg)'
    } else {
      yellowEyes.style.left = (52 + yellowPos.faceX) + 'px'
      yellowEyes.style.top = (40 + yellowPos.faceY) + 'px'
      const yo = calcPupilOffset(yellowPupilL, 5)
      yellowPupilL.style.transform = `translate(${yo.x}px, ${yo.y}px)`
      yellowPupilR.style.transform = `translate(${yo.x}px, ${yo.y}px)`
      yellowMouth.style.left = (40 + yellowPos.faceX) + 'px'
      yellowMouth.style.top = (88 + yellowPos.faceY) + 'px'
      yellowMouth.style.transform = 'rotate(0deg)'
    }
  }

  // ---- 密码可见切换 ----
  function handleToggle() {
    showPassword = !showPassword
    passwordInput.type = showPassword ? 'text' : 'password'
    eyeIcon.style.display = showPassword ? 'block' : 'none'
    eyeOffIcon.style.display = showPassword ? 'none' : 'block'
    if (showPassword) schedulePeek()
    updateCharacters()
  }

  // ---- 鼠标跟随 ----
  function handleMouseMove(e: MouseEvent) {
    mouseX = e.clientX
    mouseY = e.clientY
    if (!isTyping && !isLoginError) updateCharacters()
  }

  // ---- 邮箱/用户名聚焦（打字对视）----
  function setTyping(typing: boolean) {
    isTyping = typing
    if (typing) {
      isLookingAtEachOther = true
      if (typingTimer) clearTimeout(typingTimer)
      typingTimer = later(() => {
        isLookingAtEachOther = false
        updateCharacters()
      }, 800)
    } else {
      isLookingAtEachOther = false
    }
    updateCharacters()
  }

  const handleEmailFocus = () => setTyping(true)
  const handleEmailBlur = () => setTyping(false)
  const handleEmailInput = () => updateCharacters()
  const handlePasswordFocus = () => { isPasswordFocused = true; updateCharacters() }
  const handlePasswordBlur = () => { isPasswordFocused = false; updateCharacters() }
  const handlePasswordInput = () => updateCharacters()

  // ---- 随机眨眼 ----
  function scheduleBlinkPurple() {
    later(() => {
      isPurpleBlinking = true
      updateCharacters()
      later(() => {
        isPurpleBlinking = false
        updateCharacters()
        scheduleBlinkPurple()
      }, 150)
    }, Math.random() * 4000 + 3000)
  }

  function scheduleBlinkBlack() {
    later(() => {
      isBlackBlinking = true
      updateCharacters()
      later(() => {
        isBlackBlinking = false
        updateCharacters()
        scheduleBlinkBlack()
      }, 150)
    }, Math.random() * 4000 + 3000)
  }

  // ---- 紫色偷看（显示密码时）----
  function schedulePeek() {
    if (passwordInput.value.length > 0 && showPassword) {
      later(() => {
        if (passwordInput.value.length > 0 && showPassword) {
          isPurplePeeking = true
          updateCharacters()
          later(() => {
            isPurplePeeking = false
            updateCharacters()
            schedulePeek()
          }, 800)
        }
      }, Math.random() * 3000 + 2000)
    }
  }

  // ---- 登录失败：沮丧 + 摇头 ----
  const shakeIds = ['purple-eyes', 'black-eyes', 'orange-eyes', 'yellow-eyes', 'yellow-mouth', 'orange-mouth']

  function triggerLoginError() {
    if (errorRecoverTimer) {
      clearTimeout(errorRecoverTimer)
      errorRecoverTimer = null
    }

    const shakeEls = shakeIds
      .map((id) => q<HTMLElement>(`#${id}`))
      .filter((el): el is HTMLElement => !!el)

    shakeEls.forEach((el) => el.classList.remove('shake-head'))
    // 强制回流，保证连续多次触发时摇头动画可重新播放
    void document.body.offsetHeight

    isLoginError = true
    isPasswordFocused = false
    updateCharacters()

    orangeMouth.classList.add('visible')

    later(() => {
      shakeEls.forEach((el) => el.classList.add('shake-head'))
    }, 350)

    errorRecoverTimer = later(() => {
      isLoginError = false
      errorRecoverTimer = null
      orangeMouth.classList.remove('visible')
      shakeEls.forEach((el) => el.classList.remove('shake-head'))
      updateCharacters()
    }, 2500)
  }

  // ---- 启动监听 ----
  toggleBtn.addEventListener('click', handleToggle)
  document.addEventListener('mousemove', handleMouseMove)
  emailInput.addEventListener('focus', handleEmailFocus)
  emailInput.addEventListener('blur', handleEmailBlur)
  emailInput.addEventListener('input', handleEmailInput)
  passwordInput.addEventListener('focus', handlePasswordFocus)
  passwordInput.addEventListener('blur', handlePasswordBlur)
  passwordInput.addEventListener('input', handlePasswordInput)

  // 初始渲染
  updateCharacters()

  // 开始眨眼调度
  scheduleBlinkPurple()
  scheduleBlinkBlack()

  function destroy() {
    document.removeEventListener('mousemove', handleMouseMove)
    toggleBtn.removeEventListener('click', handleToggle)
    emailInput.removeEventListener('focus', handleEmailFocus)
    emailInput.removeEventListener('blur', handleEmailBlur)
    emailInput.removeEventListener('input', handleEmailInput)
    passwordInput.removeEventListener('focus', handlePasswordFocus)
    passwordInput.removeEventListener('blur', handlePasswordBlur)
    passwordInput.removeEventListener('input', handlePasswordInput)
    timers.forEach((t) => clearTimeout(t))
  }

  return { triggerLoginError, destroy }
}
