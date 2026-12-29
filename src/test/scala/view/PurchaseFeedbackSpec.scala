package view

import controller.PurchaseFeedback
import model.data.ResultStatus.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class PurchaseFeedbackSpec extends AnyWordSpec with Matchers:
  "PurchaseFeedback" should:
    "provide a clear explanation for every rejected purchase status" in:
      Map(
        NotPurchasable    -> "This space cannot be purchased.",
        OwnerIsYou        -> "You already own this property.",
        AlreadyOwned      -> "Another player owns this property.",
        InsufficientFunds -> "Not enough money to buy this property.",
        PlayerBankrupt    -> "Bankrupt players cannot buy property.",
        GameOver          -> "The game is over; no property can be purchased."
      ).foreach { case (status, message) =>
        PurchaseFeedback.message(status) shouldBe Some(message)
      }

    "not show an error for a successful purchase" in:
      PurchaseFeedback.message(Success) shouldBe None
