import XCTest

/// Gerçek iPhone derlemesinde baştan sona akış: bölüm aç, ipucuyla yakınlaş, boya, çık, yeniden aç, ayarlar.
final class FlowTests: XCTestCase {
  private let app = XCUIApplication()

  private func find(_ tag: String, _ wait: TimeInterval = 40) -> XCUIElement {
    let e = app.descendants(matching: .any).matching(identifier: tag).firstMatch
    if !e.waitForExistence(timeout: wait) { // neden görünmediği günlükten anlaşılsın
      shot("hata-\(tag)")
      try? "durum \(app.state.rawValue)\n\(app.debugDescription)".write(toFile: "/tmp/tual-ios/hata.txt", atomically: true, encoding: .utf8)
      XCTFail("\(tag) görünmedi")
    }
    return e
  }

  private func shot(_ name: String) {
    Thread.sleep(forTimeInterval: 3)
    let dir = URL(fileURLWithPath: "/tmp/tual-ios")
    try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
    try? XCUIScreen.main.screenshot().pngRepresentation.write(to: dir.appendingPathComponent("\(name).png"))
  }

  func testPaintFlow() {
    continueAfterFailure = false
    app.launch()
    _ = find("play", 120)
    shot("1-bolumler")
    find("play").tap()
    _ = find("canvas")
    shot("2-boyama")
    // ipucu seçili rengin en büyük parçasını ortaya getirir; ortaya dokunmak onu boyar
    for _ in 0..<3 {
      find("hint").tap()
      Thread.sleep(forTimeInterval: 2)
      find("canvas").coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
      Thread.sleep(forTimeInterval: 1)
    }
    shot("3-ipucu-ve-boya")
    find("canvas").pinch(withScale: 2, velocity: 2)
    shot("4-yakin")
    find("fit").tap()
    let painted = find("percent").label
    XCTAssertFalse(painted.contains("%0"), "hiç parça boyanmadı: \(painted)")
    find("menu").tap()
    _ = find("menu_big")
    shot("5-menu")
    find("menu_exit").tap()
    _ = find("play")
    app.terminate()
    app.launch()
    find("play", 120).tap()
    _ = find("canvas")
    XCTAssertEqual(find("percent").label, painted, "ilerleme saklanmadı")
    shot("6-yeniden-acilis")
    find("back").tap()
    find("tab_daily").tap(); _ = find("daily_open"); shot("7-gunun-resmi")
    find("tab_settings").tap(); _ = find("set_theme"); shot("8-ayarlar")
    XCTAssertEqual(app.state, .runningForeground)
  }
}
